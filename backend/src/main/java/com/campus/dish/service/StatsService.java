package com.campus.dish.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.dish.dto.CanteenSatisfactionVO;
import com.campus.dish.dto.OverviewVO;
import com.campus.dish.dto.PublicStatsVO;
import com.campus.dish.dto.RankingVO;
import com.campus.dish.dto.ScoreDistVO;
import com.campus.dish.dto.TrendPointVO;
import com.campus.dish.entity.Canteen;
import com.campus.dish.entity.Dish;
import com.campus.dish.entity.Stall;
import com.campus.dish.mapper.CanteenMapper;
import com.campus.dish.mapper.DishMapper;
import com.campus.dish.mapper.ReportMapper;
import com.campus.dish.mapper.ReviewMapper;
import com.campus.dish.mapper.StallMapper;
import com.campus.dish.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 管理端数据看板统计。
 */
@Service
@RequiredArgsConstructor
public class StatsService {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final UserMapper userMapper;
    private final DishMapper dishMapper;
    private final ReviewMapper reviewMapper;
    private final ReportMapper reportMapper;
    private final StallMapper stallMapper;
    private final CanteenMapper canteenMapper;
    private final CacheService cacheService;

    private static final String PUBLIC_STATS_KEY = "stats:public";

    /**
     * 公开平台概览（首页、登录页展示，无需登录）：
     * 食堂数、窗口数、在售菜品数、注册用户数、已通过评价数、综合平均分、好评率（综合分 ≥ 4）。
     */
    public PublicStatsVO publicStats() {
        PublicStatsVO cached = cacheService.get(PUBLIC_STATS_KEY, PublicStatsVO.class);
        if (cached != null) {
            return cached;
        }
        long canteenCount = count(canteenMapper.selectCount(Wrappers.<Canteen>lambdaQuery().eq(Canteen::getStatus, 1)));
        long stallCount = count(stallMapper.selectCount(Wrappers.<Stall>lambdaQuery().eq(Stall::getStatus, 1)));
        long dishCount = count(dishMapper.selectCount(Wrappers.<Dish>lambdaQuery().eq(Dish::getStatus, 1)));
        long userCount = count(userMapper.selectCount(null));
        List<com.campus.dish.entity.Review> reviews = reviewMapper.selectList(Wrappers.<com.campus.dish.entity.Review>lambdaQuery()
                .select(com.campus.dish.entity.Review::getScoreOverall)
                .eq(com.campus.dish.entity.Review::getStatus, ReviewService.STATUS_APPROVED));
        long reviewCount = reviews.size();
        BigDecimal avgScore = BigDecimal.ZERO;
        double goodRate = 0;
        if (reviewCount > 0) {
            BigDecimal sum = BigDecimal.ZERO;
            long good = 0;
            for (com.campus.dish.entity.Review r : reviews) {
                if (r.getScoreOverall() == null) {
                    continue;
                }
                sum = sum.add(r.getScoreOverall());
                if (r.getScoreOverall().doubleValue() >= 4.0) {
                    good++;
                }
            }
            avgScore = sum.divide(BigDecimal.valueOf(reviewCount), 2, RoundingMode.HALF_UP);
            goodRate = Math.round(good * 1000.0 / reviewCount) / 10.0;
        }
        PublicStatsVO vo = new PublicStatsVO(canteenCount, stallCount, dishCount, userCount, reviewCount, avgScore, goodRate);
        cacheService.put(PUBLIC_STATS_KEY, vo, Duration.ofSeconds(60));
        return vo;
    }

    /**
     * 管理端看板：各食堂满意度（按已通过评价聚合口味 / 性价比 / 卫生 / 综合平均分与好评率）。
     */
    public List<CanteenSatisfactionVO> canteenSatisfaction() {
        List<Canteen> canteens = canteenMapper.selectList(Wrappers.<Canteen>lambdaQuery()
                .orderByAsc(Canteen::getId));
        List<Dish> dishes = dishMapper.selectList(Wrappers.<Dish>lambdaQuery()
                .select(Dish::getId, Dish::getCanteenId, Dish::getStatus));
        Map<Long, Long> dishCanteen = new HashMap<>();
        Map<Long, Long> dishCountByCanteen = new HashMap<>();
        for (Dish d : dishes) {
            if (d.getId() == null || d.getCanteenId() == null) {
                continue;
            }
            dishCanteen.put(d.getId(), d.getCanteenId());
            if (d.getStatus() != null && d.getStatus() == 1) {
                dishCountByCanteen.merge(d.getCanteenId(), 1L, Long::sum);
            }
        }
        // 每个食堂的累加器： [count, sumTaste, sumPrice, sumHygiene, sumOverall, good]
        Map<Long, long[]> agg = new HashMap<>();
        List<com.campus.dish.entity.Review> reviews = reviewMapper.selectList(Wrappers.<com.campus.dish.entity.Review>lambdaQuery()
                .eq(com.campus.dish.entity.Review::getStatus, ReviewService.STATUS_APPROVED));
        for (com.campus.dish.entity.Review r : reviews) {
            Long cid = dishCanteen.get(r.getDishId());
            if (cid == null) {
                continue;
            }
            long[] a = agg.computeIfAbsent(cid, k -> new long[6]);
            a[0]++;
            a[1] += r.getScoreTaste() == null ? 0 : r.getScoreTaste();
            a[2] += r.getScorePrice() == null ? 0 : r.getScorePrice();
            a[3] += r.getScoreHygiene() == null ? 0 : r.getScoreHygiene();
            if (r.getScoreOverall() != null) {
                a[4] += Math.round(r.getScoreOverall().doubleValue() * 100);
                if (r.getScoreOverall().doubleValue() >= 4.0) {
                    a[5]++;
                }
            }
        }
        List<CanteenSatisfactionVO> result = new ArrayList<>();
        for (Canteen c : canteens) {
            long[] a = agg.getOrDefault(c.getId(), new long[6]);
            long cnt = a[0];
            BigDecimal avgScore = cnt == 0 ? BigDecimal.ZERO
                    : BigDecimal.valueOf(a[4]).divide(BigDecimal.valueOf(cnt * 100L), 2, RoundingMode.HALF_UP);
            BigDecimal avgTaste = cnt == 0 ? BigDecimal.ZERO
                    : BigDecimal.valueOf(a[1]).divide(BigDecimal.valueOf(cnt), 2, RoundingMode.HALF_UP);
            BigDecimal avgPrice = cnt == 0 ? BigDecimal.ZERO
                    : BigDecimal.valueOf(a[2]).divide(BigDecimal.valueOf(cnt), 2, RoundingMode.HALF_UP);
            BigDecimal avgHygiene = cnt == 0 ? BigDecimal.ZERO
                    : BigDecimal.valueOf(a[3]).divide(BigDecimal.valueOf(cnt), 2, RoundingMode.HALF_UP);
            double goodRate = cnt == 0 ? 0 : Math.round(a[5] * 1000.0 / cnt) / 10.0;
            result.add(new CanteenSatisfactionVO(c.getId(), c.getName(),
                    dishCountByCanteen.getOrDefault(c.getId(), 0L), cnt,
                    avgScore, avgTaste, avgPrice, avgHygiene, goodRate));
        }
        return result;
    }

    /**
     * 看板总览：用户数、菜品数、评价数、待审核数、待处理举报数、今日新增评价、今日新增用户、综合平均分。
     */
    public OverviewVO overview() {
        long userCount = count(userMapper.selectCount(null));
        long dishCount = count(dishMapper.selectCount(null));
        long reviewCount = count(reviewMapper.selectCount(null));
        long pendingReview = count(reviewMapper.selectCount(Wrappers.<com.campus.dish.entity.Review>lambdaQuery()
                .eq(com.campus.dish.entity.Review::getStatus, ReviewService.STATUS_PENDING)));
        long pendingReport = count(reportMapper.selectCount(Wrappers.<com.campus.dish.entity.Report>lambdaQuery()
                .eq(com.campus.dish.entity.Report::getStatus, 0)));
        LocalDate today = LocalDate.now();
        long todayReview = count(reviewMapper.selectCount(Wrappers.<com.campus.dish.entity.Review>lambdaQuery()
                .ge(com.campus.dish.entity.Review::getCreateTime, today.atStartOfDay())));
        long todayUser = count(userMapper.selectCount(Wrappers.<com.campus.dish.entity.User>lambdaQuery()
                .ge(com.campus.dish.entity.User::getCreateTime, today.atStartOfDay())));

        BigDecimal avgScore = BigDecimal.ZERO;
        List<BigDecimal> scores = reviewMapper.selectList(Wrappers.<com.campus.dish.entity.Review>lambdaQuery()
                        .select(com.campus.dish.entity.Review::getScoreOverall)
                        .eq(com.campus.dish.entity.Review::getStatus, ReviewService.STATUS_APPROVED))
                .stream().map(com.campus.dish.entity.Review::getScoreOverall).filter(Objects::nonNull).toList();
        if (!scores.isEmpty()) {
            BigDecimal sum = scores.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            avgScore = sum.divide(BigDecimal.valueOf(scores.size()), 2, RoundingMode.HALF_UP);
        }
        return new OverviewVO(userCount, dishCount, reviewCount, pendingReview, pendingReport, todayReview, todayUser, avgScore);
    }

    /**
     * 近 N 天评价数量趋势（含今天，无数据的日期补 0）。
     */
    public List<TrendPointVO> trend(Integer days) {
        int n = (days == null || days < 1 || days > 90) ? 7 : days;
        LocalDate start = LocalDate.now().minusDays(n - 1L);
        List<Map<String, Object>> rows = reviewMapper.countByDate(start.atStartOfDay());
        Map<String, Long> countMap = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Object date = firstNonNull(getIgnoreCase(row, "date"));
            Object cnt = getIgnoreCase(row, "count");
            if (date != null && cnt instanceof Number num) {
                countMap.put(date.toString(), num.longValue());
            }
        }
        List<TrendPointVO> result = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            String key = start.plusDays(i).format(DAY);
            result.add(new TrendPointVO(key, countMap.getOrDefault(key, 0L)));
        }
        return result;
    }

    /**
     * 评分分布：1-5 星各有多少条已通过的评价。
     */
    public List<ScoreDistVO> scoreDistribution() {
        Map<Integer, Long> map = new HashMap<>();
        for (Map<String, Object> row : reviewMapper.scoreDistribution()) {
            Object score = getIgnoreCase(row, "score");
            Object cnt = getIgnoreCase(row, "count");
            if (score instanceof Number s && cnt instanceof Number c) {
                map.put(s.intValue(), c.longValue());
            }
        }
        List<ScoreDistVO> result = new ArrayList<>(5);
        for (int s = 5; s >= 1; s--) {
            result.add(new ScoreDistVO(s, map.getOrDefault(s, 0L)));
        }
        return result;
    }

    /**
     * 菜品热度排行 Top N：热度 = 综合分×10 + 评价数×1.5 + 收藏数×2。
     */
    public List<RankingVO> ranking(Integer topN) {
        int n = topN == null ? 10 : Math.max(1, Math.min(topN, 50));
        List<Dish> dishes = dishMapper.selectList(Wrappers.<Dish>lambdaQuery().eq(Dish::getStatus, 1));
        List<Dish> top = dishes.stream()
                .sorted(Comparator.comparingDouble(this::heat).reversed()
                        .thenComparing(Dish::getId))
                .limit(n)
                .toList();
        List<Long> stallIds = top.stream().map(Dish::getStallId).filter(Objects::nonNull).distinct().toList();
        Map<Long, String> stallNames = stallIds.isEmpty() ? Map.of()
                : stallMapper.selectBatchIds(stallIds).stream()
                .collect(Collectors.toMap(Stall::getId, Stall::getName, (a, b) -> a));

        return top.stream().map(d -> new RankingVO(
                d.getId(), d.getName(), stallNames.get(d.getStallId()),
                d.getAvgScore(), d.getReviewCount(), d.getFavoriteCount(),
                Math.round(heat(d) * 100) / 100.0)).toList();
    }

    private double heat(Dish d) {
        double avg = d.getAvgScore() == null ? 0 : d.getAvgScore().doubleValue();
        int rc = d.getReviewCount() == null ? 0 : d.getReviewCount();
        int fc = d.getFavoriteCount() == null ? 0 : d.getFavoriteCount();
        return avg * 10 + rc * 1.5 + fc * 2;
    }

    private Object getIgnoreCase(Map<String, Object> map, String key) {
        if (map == null) {
            return null;
        }
        if (map.containsKey(key)) {
            return map.get(key);
        }
        for (Map.Entry<String, Object> e : map.entrySet()) {
            if (e.getKey() != null && e.getKey().equalsIgnoreCase(key)) {
                return e.getValue();
            }
        }
        return null;
    }

    private Object firstNonNull(Object... values) {
        for (Object v : values) {
            if (v != null) {
                return v;
            }
        }
        return null;
    }

    private long count(Long value) {
        return value == null ? 0 : value;
    }
}