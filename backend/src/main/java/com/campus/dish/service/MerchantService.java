package com.campus.dish.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.dish.common.BusinessException;
import com.campus.dish.common.PageResult;
import com.campus.dish.dto.DishListVO;
import com.campus.dish.dto.DishSaveRequest;
import com.campus.dish.dto.MerchantStatsVO;
import com.campus.dish.dto.MerchantTrendVO;
import com.campus.dish.dto.ReviewVO;
import com.campus.dish.dto.StallVO;
import com.campus.dish.entity.Dish;
import com.campus.dish.entity.Favorite;
import com.campus.dish.entity.Review;
import com.campus.dish.entity.Stall;
import com.campus.dish.entity.Tag;
import com.campus.dish.mapper.DishMapper;
import com.campus.dish.mapper.DishTagMapper;
import com.campus.dish.mapper.FavoriteMapper;
import com.campus.dish.mapper.ReviewMapper;
import com.campus.dish.mapper.StallMapper;
import com.campus.dish.mapper.TagMapper;
import com.campus.dish.security.LoginUser;
import com.campus.dish.security.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MerchantService {

    private final StallMapper stallMapper;
    private final DishMapper dishMapper;
    private final DishTagMapper dishTagMapper;
    private final TagMapper tagMapper;
    private final ReviewMapper reviewMapper;
    private final FavoriteMapper favoriteMapper;
    private final StallService stallService;
    private final ReviewService reviewService;
    private final DishViewAssembler assembler;

    public List<StallVO> myStalls() {
        LoginUser user = UserContext.require();
        return stallService.listByOwner(user.id());
    }

    public PageResult<DishListVO> pageDishes(String keyword, Integer status, Integer page, Integer size) {
        LoginUser user = UserContext.require();
        int pageNo = page == null || page < 1 ? 1 : page;
        int pageSize = size == null || size < 1 ? 10 : Math.min(size, 50);
        List<Long> stallIds = ownedStalls(user.id()).stream().map(Stall::getId).toList();
        if (stallIds.isEmpty()) {
            return PageResult.of(List.of(), 0, pageNo, pageSize);
        }
        Page<Dish> p = dishMapper.selectPage(new Page<>(pageNo, pageSize), Wrappers.<Dish>lambdaQuery()
                .in(Dish::getStallId, stallIds)
                .like(StringUtils.hasText(keyword), Dish::getName, keyword)
                .eq(status != null, Dish::getStatus, status)
                .orderByDesc(Dish::getCreateTime)
                .orderByDesc(Dish::getId));
        return PageResult.of(assembler.toVOList(p.getRecords()), p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Transactional(rollbackFor = Exception.class)
    public DishListVO createDish(DishSaveRequest req) {
        LoginUser user = UserContext.require();
        List<Stall> stalls = ownedStalls(user.id());
        if (stalls.isEmpty()) {
            throw BusinessException.forbidden("当前账号尚未绑定窗口，请联系管理员");
        }
        Stall stall = stalls.get(0);
        if (req.stallId() != null) {
            stall = stalls.stream().filter(s -> s.getId().equals(req.stallId())).findFirst()
                    .orElseThrow(() -> BusinessException.forbidden("无权在该窗口新增菜品"));
        }

        Dish dish = new Dish();
        dish.setStallId(stall.getId());
        dish.setCanteenId(stall.getCanteenId());
        dish.setName(req.name());
        dish.setPrice(req.price());
        dish.setCoverImg(req.coverImg());
        dish.setDescription(req.description());
        dish.setCategory(StringUtils.hasText(req.category()) ? req.category() : "荤菜");
        dish.setSpicyLevel(req.spicyLevel() != null ? req.spicyLevel() : 0);
        dish.setStatus(req.status() != null ? req.status() : 1);
        dish.setAvgScore(BigDecimal.ZERO);
        dish.setScoreTaste(BigDecimal.ZERO);
        dish.setScorePrice(BigDecimal.ZERO);
        dish.setScoreHygiene(BigDecimal.ZERO);
        dish.setReviewCount(0);
        dish.setFavoriteCount(0);
        dishMapper.insert(dish);

        saveTags(dish.getId(), req.tagIds());
        return assembler.toVO(dishMapper.selectById(dish.getId()));
    }

    @Transactional(rollbackFor = Exception.class)
    public DishListVO updateDish(Long id, DishSaveRequest req) {
        LoginUser user = UserContext.require();
        Dish old = requireOwnedDish(id, user.id());

        Dish update = new Dish();
        update.setId(id);
        if (StringUtils.hasText(req.name())) {
            update.setName(req.name());
        }
        if (req.price() != null) {
            update.setPrice(req.price());
        }
        if (req.coverImg() != null) {
            update.setCoverImg(req.coverImg());
        }
        if (req.description() != null) {
            update.setDescription(req.description());
        }
        if (StringUtils.hasText(req.category())) {
            update.setCategory(req.category());
        }
        if (req.spicyLevel() != null) {
            update.setSpicyLevel(req.spicyLevel());
        }
        if (req.status() != null) {
            update.setStatus(req.status());
        }
        dishMapper.updateById(update);

        if (req.tagIds() != null) {
            dishTagMapper.deleteByDishId(id);
            saveTags(id, req.tagIds());
        }
        return assembler.toVO(dishMapper.selectById(old.getId()));
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateDishStatus(Long id, Integer status) {
        LoginUser user = UserContext.require();
        requireOwnedDish(id, user.id());
        Dish update = new Dish();
        update.setId(id);
        update.setStatus(status);
        dishMapper.updateById(update);
    }

    public PageResult<ReviewVO> dishReviews(Long dishId, Integer page, Integer size) {
        LoginUser user = UserContext.require();
        requireOwnedDish(dishId, user.id());
        return reviewService.pageByDishForMerchant(dishId, page, size);
    }

    /**
     * 删除菜品：没有任何评价记录时物理删除（同时清理标签、收藏）；已有评价则改为下架保留，避免破坏历史评价。
     *
     * @return true 物理删除；false 仅下架保留
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteDish(Long id) {
        LoginUser user = UserContext.require();
        requireOwnedDish(id, user.id());
        Long reviewCount = reviewMapper.selectCount(Wrappers.<Review>lambdaQuery().eq(Review::getDishId, id));
        if (reviewCount != null && reviewCount > 0) {
            Dish update = new Dish();
            update.setId(id);
            update.setStatus(0);
            dishMapper.updateById(update);
            return false;
        }
        dishTagMapper.deleteByDishId(id);
        favoriteMapper.delete(Wrappers.<Favorite>lambdaQuery().eq(Favorite::getDishId, id));
        dishMapper.deleteById(id);
        return true;
    }

    /**
     * 回复评价（委托 ReviewService 做归属校验）。
     */
    @Transactional(rollbackFor = Exception.class)
    public ReviewVO replyReview(Long reviewId, String content) {
        return reviewService.reply(reviewId, content);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteReply(Long reviewId) {
        reviewService.deleteReply(reviewId);
    }

    /**
     * 近 N 天经营趋势：每天的评价数与好评率（综合分 ≥ 4 记为好评），只统计已通过的评价。
     */
    public List<MerchantTrendVO> trend(Integer days) {
        LoginUser user = UserContext.require();
        int n = (days == null || days < 1 || days > 30) ? 7 : days;
        LocalDate start = LocalDate.now().minusDays(n - 1L);
        DateTimeFormatter day = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        List<Stall> stalls = ownedStalls(user.id());
        List<Long> dishIds = stalls.isEmpty() ? List.of()
                : dishMapper.selectList(Wrappers.<Dish>lambdaQuery().in(Dish::getStallId,
                        stalls.stream().map(Stall::getId).toList())).stream().map(Dish::getId).toList();

        Map<String, long[]> agg = new HashMap<>(); // key: yyyy-MM-dd → [total, good]
        if (!dishIds.isEmpty()) {
            List<Review> reviews = reviewMapper.selectList(Wrappers.<Review>lambdaQuery()
                    .in(Review::getDishId, dishIds)
                    .eq(Review::getStatus, ReviewService.STATUS_APPROVED)
                    .ge(Review::getCreateTime, start.atStartOfDay()));
            for (Review r : reviews) {
                if (r.getCreateTime() == null) {
                    continue;
                }
                long[] arr = agg.computeIfAbsent(r.getCreateTime().toLocalDate().format(day), k -> new long[2]);
                arr[0]++;
                if (r.getScoreOverall() != null && r.getScoreOverall().doubleValue() >= 4.0) {
                    arr[1]++;
                }
            }
        }
        List<MerchantTrendVO> result = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            String key = start.plusDays(i).format(day);
            long[] arr = agg.getOrDefault(key, new long[2]);
            long total = arr[0];
            double rate = total == 0 ? 0 : Math.round(arr[1] * 1000.0 / total) / 10.0;
            result.add(new MerchantTrendVO(key, total, rate));
        }
        return result;
    }

    public MerchantStatsVO stats() {
        LoginUser user = UserContext.require();
        List<Long> stallIds = ownedStalls(user.id()).stream().map(Stall::getId).toList();
        List<Dish> dishes = stallIds.isEmpty() ? List.of()
                : dishMapper.selectList(Wrappers.<Dish>lambdaQuery().in(Dish::getStallId, stallIds));
        if (dishes.isEmpty()) {
            return new MerchantStatsVO(0, BigDecimal.ZERO, 0, 0, 0, List.of());
        }
        List<Long> dishIds = dishes.stream().map(Dish::getId).toList();
        List<Review> approved = reviewMapper.selectList(Wrappers.<Review>lambdaQuery()
                .in(Review::getDishId, dishIds).eq(Review::getStatus, ReviewService.STATUS_APPROVED));

        long reviewCount = approved.size();
        long goodCount = approved.stream()
                .filter(r -> r.getScoreOverall() != null && r.getScoreOverall().doubleValue() >= 4.0).count();
        double goodRate = reviewCount == 0 ? 0 : Math.round(goodCount * 1000.0 / reviewCount) / 10.0;
        BigDecimal avgScore = BigDecimal.ZERO;
        if (reviewCount > 0) {
            BigDecimal sum = approved.stream().map(Review::getScoreOverall).filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            avgScore = sum.divide(BigDecimal.valueOf(reviewCount), 2, RoundingMode.HALF_UP);
        }
        long onSaleCount = dishes.stream().filter(d -> d.getStatus() != null && d.getStatus() == 1).count();

        List<Dish> topDishes = dishes.stream()
                .sorted(Comparator.comparingInt((Dish d) -> d.getReviewCount() == null ? 0 : d.getReviewCount()).reversed()
                        .thenComparing(d -> d.getAvgScore() == null ? BigDecimal.ZERO : d.getAvgScore(), Comparator.reverseOrder())
                        .thenComparing(Dish::getId))
                .limit(5)
                .toList();

        return new MerchantStatsVO(goodRate, avgScore, reviewCount, dishes.size(), onSaleCount,
                assembler.toVOList(topDishes));
    }

    private List<Stall> ownedStalls(Long userId) {
        return stallMapper.selectList(Wrappers.<Stall>lambdaQuery()
                .eq(Stall::getOwnerId, userId).orderByAsc(Stall::getId));
    }

    private Dish requireOwnedDish(Long dishId, Long userId) {
        Dish dish = dishMapper.selectById(dishId);
        if (dish == null) {
            throw BusinessException.notFound("菜品不存在");
        }
        Long owned = stallMapper.selectCount(Wrappers.<Stall>lambdaQuery()
                .eq(Stall::getId, dish.getStallId()).eq(Stall::getOwnerId, userId));
        if (owned == null || owned == 0) {
            throw BusinessException.forbidden("无权操作该菜品");
        }
        return dish;
    }

    private void saveTags(Long dishId, List<Long> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return;
        }
        List<Long> validIds = tagIds.stream().filter(Objects::nonNull).distinct().toList();
        if (validIds.isEmpty()) {
            return;
        }
        Map<Long, Tag> exists = tagMapper.selectBatchIds(validIds).stream()
                .collect(Collectors.toMap(Tag::getId, t -> t, (a, b) -> a));
        for (Long tagId : validIds) {
            if (exists.containsKey(tagId)) {
                dishTagMapper.insert(dishId, tagId);
            }
        }
    }
}