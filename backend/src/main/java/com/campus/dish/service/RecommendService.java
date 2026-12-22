package com.campus.dish.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.dish.common.BusinessException;
import com.campus.dish.dto.DishListVO;
import com.campus.dish.dto.FeedbackRequest;
import com.campus.dish.dto.HomeVO;
import com.campus.dish.dto.NoticeVO;
import com.campus.dish.dto.RecommendItemVO;
import com.campus.dish.entity.Dish;
import com.campus.dish.entity.DishTag;
import com.campus.dish.entity.Favorite;
import com.campus.dish.entity.RecommendLog;
import com.campus.dish.entity.Review;
import com.campus.dish.entity.Tag;
import com.campus.dish.entity.UserTaste;
import com.campus.dish.mapper.DishMapper;
import com.campus.dish.mapper.DishTagMapper;
import com.campus.dish.mapper.FavoriteMapper;
import com.campus.dish.mapper.RecommendLogMapper;
import com.campus.dish.mapper.ReviewMapper;
import com.campus.dish.mapper.TagMapper;
import com.campus.dish.mapper.UserTasteMapper;
import com.campus.dish.security.LoginUser;
import com.campus.dish.security.UserContext;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 混合推荐引擎（毕业设计亮点模块）：
 *   1. HOT     热门 / 评分兜底 —— 解决新用户、新菜品冷启动
 *   2. CONTENT 基于内容 —— 用户历史评分 + 收藏的标签偏好、价格偏好、辣度偏好
 *   3. CF      基于用户的协同过滤 —— 用户-菜品评分矩阵（收藏视为 4 分隐式评分），余弦相似度
 *   4. RULE    规则推荐 —— 排除已评价/不感兴趣/下架，命中「减脂等饮食标签 + 价格区间」时标注
 *   5. 可解释   每条推荐带 strategy + reason（如"你常给麻辣口味的菜品打高分"）
 *   6. 埋点     每次推荐写入 recommend_log，点击/不感兴趣写入 FEEDBACK 记录用于负反馈过滤
 */
@Service
@RequiredArgsConstructor
public class RecommendService {

    /** 评价数低于该值视为冷启动用户，直接降级为热门兜底 */
    private static final int MIN_REVIEWS_FOR_PERSONAL = 3;

    private final DishMapper dishMapper;
    private final ReviewMapper reviewMapper;
    private final FavoriteMapper favoriteMapper;
    private final DishTagMapper dishTagMapper;
    private final TagMapper tagMapper;
    private final UserTasteMapper userTasteMapper;
    private final RecommendLogMapper recommendLogMapper;
    private final DishViewAssembler assembler;
    private final NoticeService noticeService;
    private final CacheService cacheService;

    // ------------------------------------------------------------------
    // 对外接口
    // ------------------------------------------------------------------

    /**
     * 首页聚合：为你推荐 + 高分榜 + 热销榜 + 公告。未登录时「为你推荐」降级为热门。
     */
    public HomeVO home() {
        return new HomeVO(
                forYou(6),
                highScore(6),
                hotList(6),
                noticeService.listPublic("NOTICE", 5)
        );
    }

    /**
     * 猜你喜欢：登录用户走混合推荐；未登录 / 冷启动用户降级为 HOT。
     */
    public List<RecommendItemVO> forYou(int size) {
        int limit = Math.max(1, Math.min(size, 30));
        List<Dish> allDishes = activeDishes();
        if (allDishes.isEmpty()) {
            return List.of();
        }
        Map<Long, Dish> dishMap = allDishes.stream()
                .collect(Collectors.toMap(Dish::getId, Function.identity(), (a, b) -> a));

        LoginUser user = UserContext.get();
        if (user == null) {
            return hotItems(allDishes, limit);
        }
        Long uid = user.id();

        List<Review> approved = reviewMapper.selectList(Wrappers.<Review>lambdaQuery()
                .eq(Review::getStatus, ReviewService.STATUS_APPROVED));
        List<Review> myReviews = approved.stream().filter(r -> uid.equals(r.getUserId())).toList();

        // ---- 冷启动：评价数 < 3 降级为热门兜底 ----
        if (myReviews.size() < MIN_REVIEWS_FOR_PERSONAL) {
            List<RecommendItemVO> hot = hotItems(allDishes, limit);
            List<RecommendItemVO> fallback = hot.stream()
                    .map(i -> new RecommendItemVO(i.dish(), "HOT", i.score(), "新同学推荐：" + i.reason()))
                    .toList();
            logRecommend(uid, fallback);
            return fallback;
        }

        // ---- 规则过滤集合 ----
        List<Favorite> allFavorites = favoriteMapper.selectList(null);
        List<RecommendLog> myLogs = recommendLogMapper.selectList(Wrappers.<RecommendLog>lambdaQuery()
                .eq(RecommendLog::getUserId, uid));
        Set<Long> disliked = myLogs.stream()
                .filter(l -> "FEEDBACK".equals(l.getStrategy()) && l.getScore() != null && l.getScore() < 0)
                .map(RecommendLog::getDishId).collect(Collectors.toSet());
        Set<Long> reviewed = approved.stream().filter(r -> uid.equals(r.getUserId()))
                .map(Review::getDishId).collect(Collectors.toSet());
        Set<Long> favorites = allFavorites.stream().filter(f -> uid.equals(f.getUserId()))
                .map(Favorite::getDishId).collect(Collectors.toSet());

        List<Dish> candidates = allDishes.stream()
                .filter(d -> !reviewed.contains(d.getId()) && !disliked.contains(d.getId()))
                .toList();
        if (candidates.isEmpty()) {
            return List.of();
        }

        Map<Long, List<Long>> dishTags = loadDishTags();
        Map<Long, Tag> tags = loadTags();

        // ---- 1) 内容画像：标签偏好、价格中心、辣度偏好 ----
        Map<Long, Double> affinity = new HashMap<>();
        double tagWeightTotal = 0;
        double priceSum = 0, priceWeight = 0, spicySum = 0, spicyWeight = 0;
        for (Review r : myReviews) {
            Dish d = dishMap.get(r.getDishId());
            if (d == null) {
                continue;
            }
            double rating = r.getScoreOverall() == null ? 3.0 : r.getScoreOverall().doubleValue();
            double w = Math.max(0.1, rating - 2.5);   // 3 星以下几乎不贡献偏好
            for (Long tagId : dishTags.getOrDefault(d.getId(), List.of())) {
                affinity.merge(tagId, w, Double::sum);
                tagWeightTotal += w;
            }
            if (rating >= 3.5) {
                priceSum += d.getPrice().doubleValue() * w;
                priceWeight += w;
                spicySum += d.getSpicyLevel() * w;
                spicyWeight += w;
            }
        }
        for (Long favId : favorites) {
            Dish d = dishMap.get(favId);
            if (d == null) {
                continue;
            }
            double w = 1.5;
            for (Long tagId : dishTags.getOrDefault(d.getId(), List.of())) {
                affinity.merge(tagId, w, Double::sum);
                tagWeightTotal += w;
            }
            priceSum += d.getPrice().doubleValue() * w;
            priceWeight += w;
            spicySum += d.getSpicyLevel() * w;
            spicyWeight += w;
        }
        if (tagWeightTotal > 0) {
            double total = tagWeightTotal;
            affinity.replaceAll((k, v) -> v / total);
        }
        double avgPrice = priceWeight > 0 ? priceSum / priceWeight : 12.0;
        double avgSpicy = spicyWeight > 0 ? spicySum / spicyWeight : 1.0;
        UserTaste taste = userTasteMapper.selectById(uid);
        if (priceWeight == 0 && taste != null && taste.getPriceMin() != null && taste.getPriceMax() != null) {
            avgPrice = (taste.getPriceMin().doubleValue() + taste.getPriceMax().doubleValue()) / 2.0;
        }

        // 内容原始匹配度（相对最大值归一化到 0-1）
        Map<Long, Double> matchedMap = new HashMap<>();
        Map<Long, Long> bestTagMap = new HashMap<>();
        double maxMatched = 0;
        for (Dish d : candidates) {
            double matched = 0;
            long bestTag = -1L;
            double bestAff = 0;
            for (Long t : dishTags.getOrDefault(d.getId(), List.of())) {
                double a = affinity.getOrDefault(t, 0.0);
                matched += a;
                if (a > bestAff) {
                    bestAff = a;
                    bestTag = t;
                }
            }
            matchedMap.put(d.getId(), matched);
            bestTagMap.put(d.getId(), bestTag);
            maxMatched = Math.max(maxMatched, matched);
        }

        // ---- 2) 协同过滤：用户-菜品评分矩阵（收藏 = 4.0 隐式评分）----
        Map<Long, Map<Long, Double>> matrix = new HashMap<>();
        for (Review r : approved) {
            if (r.getScoreOverall() == null) {
                continue;
            }
            matrix.computeIfAbsent(r.getUserId(), k -> new HashMap<>())
                    .put(r.getDishId(), r.getScoreOverall().doubleValue());
        }
        for (Favorite f : allFavorites) {
            matrix.computeIfAbsent(f.getUserId(), k -> new HashMap<>())
                    .merge(f.getDishId(), 4.0, Math::max);
        }
        Map<Long, Double> mine = matrix.getOrDefault(uid, Map.of());
        Map<Long, Double> similarities = new HashMap<>();
        for (Map.Entry<Long, Map<Long, Double>> e : matrix.entrySet()) {
            if (e.getKey().equals(uid)) {
                continue;
            }
            double sim = cosine(mine, e.getValue());
            if (sim > 0.05) {
                similarities.put(e.getKey(), sim);
            }
        }
        Map<Long, Double> cfMap = new HashMap<>();
        Map<Long, String> cfReasonMap = new HashMap<>();
        boolean cfAvailable = false;
        for (Dish d : candidates) {
            double num = 0, den = 0;
            int raters = 0, good = 0;
            for (Map.Entry<Long, Double> e : similarities.entrySet()) {
                Map<Long, Double> other = matrix.get(e.getKey());
                Double rvd = other == null ? null : other.get(d.getId());
                if (rvd == null) {
                    continue;
                }
                num += e.getValue() * rvd;
                den += e.getValue();
                raters++;
                if (rvd >= 4.0) {
                    good++;
                }
            }
            if (den > 0) {
                double predicted = num / den; // 1-5 分
                double cf = clamp01((predicted - 1) / 4.0) * (0.6 + 0.4 * Math.min(1.0, raters / 2.0));
                cfMap.put(d.getId(), cf);
                if (cf > 0) {
                    cfAvailable = true;
                }
                double rate = (double) good / raters;
                cfReasonMap.put(d.getId(), raters >= 2
                        ? "和你口味相似的 " + raters + " 位同学里好评率 " + Math.round(rate * 100) + "%"
                        : "和你口味相似的同学都在点");
            } else {
                cfMap.put(d.getId(), 0.0);
            }
        }

        // ---- 3) 热门兜底分 ----
        Map<Long, Double> hotMap = new HashMap<>();
        for (Dish d : candidates) {
            hotMap.put(d.getId(), hotScore(d));
        }

        // ---- 4) 加权融合 + 可解释 ----
        double wContent = cfAvailable ? 0.35 : 0.65;
        double wCf = cfAvailable ? 0.45 : 0.0;
        double wHot = cfAvailable ? 0.20 : 0.35;

        List<Scored> scored = new ArrayList<>();
        for (Dish d : candidates) {
            double matched = matchedMap.getOrDefault(d.getId(), 0.0);
            double tagNorm = maxMatched > 0 ? matched / maxMatched : 0;
            double priceScore = 1 - Math.min(1.0, Math.abs(d.getPrice().doubleValue() - avgPrice) / Math.max(avgPrice, 8.0));
            double spicyScore = 1 - Math.min(1.0, Math.abs(d.getSpicyLevel() - avgSpicy) / 3.0);
            double contentScore = 0.65 * tagNorm + 0.20 * priceScore + 0.15 * spicyScore;

            double cfScore = cfMap.getOrDefault(d.getId(), 0.0);
            double hot = hotMap.getOrDefault(d.getId(), 0.0);
            double finalScore = wContent * contentScore + wCf * cfScore + wHot * hot;

            String strategy;
            String reason;
            Long bestTagId = bestTagMap.get(d.getId());
            double bestAff = bestTagId == null ? 0 : affinity.getOrDefault(bestTagId, 0.0);

            if (cfAvailable && cfScore > 0 && cfScore >= contentScore && cfScore >= hot) {
                strategy = "CF";
                reason = cfReasonMap.getOrDefault(d.getId(), "和你口味相似的同学都在点");
            } else if (bestTagId != null && bestTagId > 0 && bestAff > 0 && contentScore >= hot) {
                Tag tag = tags.get(bestTagId);
                String tagName = tag != null ? tag.getName() : "";
                boolean diet = tag != null && "DIET".equals(tag.getType());
                if (diet && priceScore >= 0.35) {
                    strategy = "RULE";
                    reason = "符合你的「" + tagName + "」与价格偏好";
                } else {
                    strategy = "CONTENT";
                    reason = contentReason(tag, tagName);
                }
            } else {
                strategy = "HOT";
                reason = hotReason(d);
            }
            scored.add(new Scored(d.getId(), strategy, round2(finalScore), reason));
        }

        scored.sort(Comparator.comparingDouble(Scored::score).reversed()
                .thenComparing(s -> hotMap.getOrDefault(s.dishId(), 0.0), Comparator.reverseOrder())
                .thenComparing(Scored::dishId));

        List<Scored> top = scored.subList(0, Math.min(limit, scored.size()));
        Map<Long, Dish> finalDishMap = dishMap;
        List<Dish> topDishes = top.stream().map(s -> finalDishMap.get(s.dishId())).toList();
        List<DishListVO> topVOs = assembler.toVOList(topDishes);

        List<RecommendItemVO> result = new ArrayList<>();
        for (int i = 0; i < top.size(); i++) {
            Scored s = top.get(i);
            result.add(new RecommendItemVO(topVOs.get(i), s.strategy(), s.score(), s.reason()));
        }
        logRecommend(uid, result);
        return result;
    }

    /**
     * 高分榜：只取有评价的菜品，按综合均分降序。
     */
    public List<DishListVO> highScore(int size) {
        int limit = Math.max(1, Math.min(size, 50));
        List<Dish> list = dishMapper.selectList(Wrappers.<Dish>lambdaQuery()
                .eq(Dish::getStatus, 1)
                .gt(Dish::getReviewCount, 0)
                .orderByDesc(Dish::getAvgScore)
                .orderByDesc(Dish::getReviewCount)
                .orderByDesc(Dish::getId)
                .last("LIMIT " + limit));
        return assembler.toVOList(list);
    }

    /**
     * 热销榜：按热度分排序（评分 60% + 评价数 25% + 收藏数 15%）。
     */
    public List<DishListVO> hotList(int size) {
        int limit = Math.max(1, Math.min(size, 50));
        List<Dish> sorted = activeDishes().stream()
                .sorted(Comparator.comparingDouble(this::hotScore).reversed())
                .limit(limit)
                .toList();
        return assembler.toVOList(sorted);
    }

    /**
     * 相似菜品（详情页"看了又看"）：同类餐 +2、共同标签每个 +1.5、同辣度 +0.8、同窗口 +1、价格接近度、评分加成。
     */
    public List<DishListVO> similar(Long dishId, int limit) {
        Dish base = dishMapper.selectById(dishId);
        if (base == null) {
            throw BusinessException.notFound("菜品不存在");
        }
        int size = Math.max(1, Math.min(limit, 20));
        String cacheKey = "recommend:similar:" + dishId + ":" + size;
        List<DishListVO> cached = cacheService.get(cacheKey, new TypeReference<List<DishListVO>>() {
        });
        if (cached != null) {
            return cached;
        }
        List<Dish> others = dishMapper.selectList(Wrappers.<Dish>lambdaQuery()
                .eq(Dish::getStatus, 1).ne(Dish::getId, dishId));
        Map<Long, List<Long>> dishTags = loadDishTags();
        List<Long> baseTags = dishTags.getOrDefault(dishId, List.of());
        double basePrice = base.getPrice() == null ? 0 : base.getPrice().doubleValue();

        List<Dish> sorted = others.stream()
                .sorted(Comparator.comparingDouble((Dish d) -> {
                    double score = 0;
                    if (Objects.equals(d.getCategory(), base.getCategory())) {
                        score += 2.0;
                    }
                    long shared = dishTags.getOrDefault(d.getId(), List.of()).stream().filter(baseTags::contains).count();
                    score += shared * 1.5;
                    if (Objects.equals(d.getSpicyLevel(), base.getSpicyLevel())) {
                        score += 0.8;
                    }
                    if (Objects.equals(d.getStallId(), base.getStallId())) {
                        score += 1.0;
                    }
                    double price = d.getPrice() == null ? 0 : d.getPrice().doubleValue();
                    score += Math.max(0, 1 - Math.abs(price - basePrice) / Math.max(basePrice, 8.0));
                    score += (d.getAvgScore() == null ? 0 : d.getAvgScore().doubleValue()) / 10.0;
                    return score;
                }).reversed())
                .limit(size)
                .toList();
        List<DishListVO> result = assembler.toVOList(sorted);
        cacheService.put(cacheKey, result, Duration.ofSeconds(120));
        return result;
    }

    /**
     * 推荐反馈埋点：CLICK 记 +1 并把最近一条未点击的对应策略曝光行标记为已点击；
     * DISLIKE 记 -1，后续推荐会把 DISLIKE 的菜品过滤掉。
     */
    @Transactional(rollbackFor = Exception.class)
    public void feedback(FeedbackRequest req) {
        LoginUser user = UserContext.require();
        Dish dish = dishMapper.selectById(req.dishId());
        if (dish == null) {
            throw BusinessException.notFound("菜品不存在");
        }
        LocalDateTime now = LocalDateTime.now();
        if ("CLICK".equals(req.action())) {
            RecommendLog latestExposure = recommendLogMapper.selectOne(Wrappers.<RecommendLog>lambdaQuery()
                    .eq(RecommendLog::getUserId, user.id())
                    .eq(RecommendLog::getDishId, req.dishId())
                    .ne(RecommendLog::getStrategy, "FEEDBACK")
                    .eq(RecommendLog::getClicked, 0)
                    .orderByDesc(RecommendLog::getCreateTime)
                    .orderByDesc(RecommendLog::getId)
                    .last("LIMIT 1"));
            if (latestExposure != null) {
                recommendLogMapper.update(null, Wrappers.<RecommendLog>lambdaUpdate()
                        .eq(RecommendLog::getId, latestExposure.getId())
                        .set(RecommendLog::getClicked, 1)
                        .set(RecommendLog::getClickedTime, now));
            }
        }
        RecommendLog log = new RecommendLog();
        log.setUserId(user.id());
        log.setDishId(req.dishId());
        log.setStrategy("FEEDBACK");
        log.setScore("CLICK".equals(req.action()) ? 1.0 : -1.0);
        log.setClicked(0);
        log.setCreateTime(now);
        String reason = "feedback:" + req.action() + (req.strategy() != null ? ":" + req.strategy() : "");
        log.setReason(reason.length() > 200 ? reason.substring(0, 200) : reason);
        recommendLogMapper.insert(log);
    }

    // ------------------------------------------------------------------
    // 内部工具
    // ------------------------------------------------------------------

    private record Scored(Long dishId, String strategy, double score, String reason) {
    }

    private List<Dish> activeDishes() {
        return dishMapper.selectList(Wrappers.<Dish>lambdaQuery()
                .eq(Dish::getStatus, 1)
                .orderByAsc(Dish::getId));
    }

    private Map<Long, List<Long>> loadDishTags() {
        Map<Long, List<Long>> map = new HashMap<>();
        for (DishTag dt : dishTagMapper.selectAll()) {
            map.computeIfAbsent(dt.getDishId(), k -> new ArrayList<>()).add(dt.getTagId());
        }
        return map;
    }

    private Map<Long, Tag> loadTags() {
        return tagMapper.selectList(null).stream()
                .collect(Collectors.toMap(Tag::getId, Function.identity(), (a, b) -> a));
    }

    /**
     * 热度分：综合评分 60% + 评价数 25% + 收藏数 15%，无评价的新菜打五折。
     */
    private double hotScore(Dish d) {
        double avg = d.getAvgScore() == null ? 0 : d.getAvgScore().doubleValue();
        int rc = d.getReviewCount() == null ? 0 : d.getReviewCount();
        int fc = d.getFavoriteCount() == null ? 0 : d.getFavoriteCount();
        double score = (avg / 5.0) * 0.60 + Math.min(1.0, rc / 8.0) * 0.25 + Math.min(1.0, fc / 5.0) * 0.15;
        if (rc == 0) {
            score *= 0.5;
        }
        return score;
    }

    private String hotReason(Dish d) {
        int rc = d.getReviewCount() == null ? 0 : d.getReviewCount();
        double avg = d.getAvgScore() == null ? 0 : d.getAvgScore().doubleValue();
        if (rc > 0) {
            return "综合评分 " + String.format("%.2f", avg) + " · " + rc + " 条好评";
        }
        return "新上架菜品，快来尝鲜";
    }

    private String contentReason(Tag tag, String tagName) {
        if (tag == null) {
            return "符合你的口味偏好";
        }
        return switch (tag.getType() == null ? "" : tag.getType()) {
            case "FLAVOR" -> "你常给" + tagName + "口味的菜品打高分";
            case "DIET" -> "符合你的「" + tagName + "」偏好";
            case "CATEGORY" -> "你常点" + tagName + "类菜品";
            default -> "符合你的口味偏好";
        };
    }

    private List<RecommendItemVO> hotItems(List<Dish> dishes, int size) {
        List<Dish> sorted = dishes.stream()
                .sorted(Comparator.comparingDouble(this::hotScore).reversed()
                        .thenComparing(Dish::getId))
                .limit(size)
                .toList();
        List<DishListVO> vos = assembler.toVOList(sorted);
        List<RecommendItemVO> result = new ArrayList<>();
        for (int i = 0; i < sorted.size(); i++) {
            Dish d = sorted.get(i);
            result.add(new RecommendItemVO(vos.get(i), "HOT", round2(hotScore(d)), hotReason(d)));
        }
        return result;
    }

    private void logRecommend(Long userId, List<RecommendItemVO> items) {
        for (RecommendItemVO item : items) {
            RecommendLog log = new RecommendLog();
            log.setUserId(userId);
            log.setDishId(item.dish().id());
            log.setStrategy(item.strategy());
            log.setScore(item.score());
            log.setReason(item.reason());
            log.setClicked(0);
            log.setCreateTime(LocalDateTime.now());
            recommendLogMapper.insert(log);
        }
    }

    /** 余弦相似度：两个用户对共同评分菜品的评分向量夹角 */
    private double cosine(Map<Long, Double> a, Map<Long, Double> b) {
        if (a.isEmpty() || b.isEmpty()) {
            return 0;
        }
        double dot = 0, normA = 0, normB = 0;
        for (Map.Entry<Long, Double> e : a.entrySet()) {
            double va = e.getValue();
            normA += va * va;
            Double vb = b.get(e.getKey());
            if (vb != null) {
                dot += va * vb;
            }
        }
        if (dot == 0) {
            return 0;
        }
        for (double vb : b.values()) {
            normB += vb * vb;
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    private double clamp01(double v) {
        return Math.max(0, Math.min(1, v));
    }

    private double round2(double v) {
        return Math.round(v * 100) / 100.0;
    }
}