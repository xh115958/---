package com.campus.dish.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.dish.common.BusinessException;
import com.campus.dish.common.PageResult;
import com.campus.dish.dto.CanteenVO;
import com.campus.dish.dto.DishDetailVO;
import com.campus.dish.dto.DishListVO;
import com.campus.dish.dto.DishQuery;
import com.campus.dish.dto.TagVO;
import com.campus.dish.entity.Canteen;
import com.campus.dish.entity.Dish;
import com.campus.dish.entity.Favorite;
import com.campus.dish.entity.Review;
import com.campus.dish.entity.Stall;
import com.campus.dish.entity.Tag;
import com.campus.dish.mapper.CanteenMapper;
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
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DishService {

    private static final List<String> DEFAULT_CATEGORIES = List.of("主食", "荤菜", "素菜", "汤品", "饮品", "小吃");

    private final DishMapper dishMapper;
    private final StallMapper stallMapper;
    private final CanteenMapper canteenMapper;
    private final TagMapper tagMapper;
    private final DishTagMapper dishTagMapper;
    private final ReviewMapper reviewMapper;
    private final FavoriteMapper favoriteMapper;
    private final DishViewAssembler assembler;
    private final CanteenService canteenService;

    /**
     * 公开菜品分页筛选：只看上架（status=1）。
     */
    public PageResult<DishListVO> page(DishQuery query) {
        return page(query, true);
    }

    /**
     * 管理端 / 商家端分页：可看下架菜品，支持按 status 筛选。
     */
    public PageResult<DishListVO> pageForAdmin(DishQuery query) {
        return page(query, false);
    }

    private PageResult<DishListVO> page(DishQuery query, boolean onlyOnSale) {
        int pageNo = query.pageNo();
        int pageSize = query.pageSize();
        LambdaQueryWrapper<Dish> wrapper = Wrappers.lambdaQuery(Dish.class);

        if (onlyOnSale) {
            wrapper.eq(Dish::getStatus, 1);
        } else if (query.getStatus() != null) {
            wrapper.eq(Dish::getStatus, query.getStatus());
        }

        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.like(Dish::getName, query.getKeyword().trim());
        }
        wrapper.eq(query.getCanteenId() != null, Dish::getCanteenId, query.getCanteenId());
        wrapper.eq(query.getStallId() != null, Dish::getStallId, query.getStallId());
        wrapper.eq(StringUtils.hasText(query.getCategory()), Dish::getCategory, query.getCategory());
        wrapper.eq(query.getSpicyLevel() != null, Dish::getSpicyLevel, query.getSpicyLevel());
        wrapper.ge(query.getMinPrice() != null, Dish::getPrice, query.getMinPrice());
        wrapper.le(query.getMaxPrice() != null, Dish::getPrice, query.getMaxPrice());

        List<Long> tagIds = parseIds(query.getTagIds());
        if (!tagIds.isEmpty()) {
            // 多标签取交集
            List<Long> matchedDishIds = dishTagMapper.selectDishIdsByAllTags(tagIds, tagIds.size());
            if (matchedDishIds.isEmpty()) {
                return PageResult.of(List.of(), 0, pageNo, pageSize);
            }
            wrapper.in(Dish::getId, matchedDishIds);
        }

        String sort = query.getSort() == null ? "score" : query.getSort();
        switch (sort) {
            case "price_asc" -> wrapper.orderByAsc(Dish::getPrice).orderByAsc(Dish::getId);
            case "price_desc" -> wrapper.orderByDesc(Dish::getPrice).orderByDesc(Dish::getId);
            case "hot" -> wrapper.orderByDesc(Dish::getReviewCount).orderByDesc(Dish::getFavoriteCount)
                    .orderByDesc(Dish::getAvgScore).orderByDesc(Dish::getId);
            case "new" -> wrapper.orderByDesc(Dish::getCreateTime).orderByDesc(Dish::getId);
            default -> wrapper.orderByDesc(Dish::getAvgScore).orderByDesc(Dish::getReviewCount)
                    .orderByDesc(Dish::getId);
        }

        Page<Dish> page = dishMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        return PageResult.of(assembler.toVOList(page.getRecords()), page.getTotal(), page.getCurrent(), page.getSize());
    }

    public DishDetailVO detail(Long id) {
        Dish d = dishMapper.selectById(id);
        if (d == null) {
            throw BusinessException.notFound("菜品不存在");
        }
        Stall stall = stallMapper.selectById(d.getStallId());
        Canteen canteen = canteenMapper.selectById(d.getCanteenId());
        List<TagVO> tags = assembler.tagsOf(d.getId());

        boolean favorited = false;
        Long myReviewId = null;
        LoginUser user = UserContext.get();
        if (user != null) {
            Long fav = favoriteMapper.selectCount(Wrappers.<Favorite>lambdaQuery()
                    .eq(Favorite::getUserId, user.id()).eq(Favorite::getDishId, id));
            favorited = fav != null && fav > 0;
            Review mine = reviewMapper.selectOne(Wrappers.<Review>lambdaQuery()
                    .eq(Review::getUserId, user.id()).eq(Review::getDishId, id));
            if (mine != null) {
                myReviewId = mine.getId();
            }
        }

        return new DishDetailVO(
                d.getId(), d.getName(), d.getPrice(), d.getCoverImg(), d.getDescription(), d.getCategory(),
                d.getSpicyLevel(), d.getAvgScore(), d.getScoreTaste(), d.getScorePrice(), d.getScoreHygiene(),
                d.getReviewCount(), d.getFavoriteCount(), d.getStatus(),
                canteen == null ? null : new DishDetailVO.Brief(canteen.getId(), canteen.getName()),
                stall == null ? null : new DishDetailVO.Brief(stall.getId(), stall.getName()),
                tags, favorited, myReviewId, d.getCreateTime()
        );
    }

    /**
     * 榜单：type = score 高分榜 / hot 热销榜 / new 新品尝鲜。
     */
    public List<DishListVO> hot(String type, Integer limit) {
        int size = limit == null || limit < 1 ? 6 : Math.min(limit, 50);
        LambdaQueryWrapper<Dish> wrapper = Wrappers.lambdaQuery(Dish.class).eq(Dish::getStatus, 1);
        String t = type == null ? "score" : type;
        switch (t) {
            case "hot" -> wrapper.orderByDesc(Dish::getReviewCount).orderByDesc(Dish::getFavoriteCount)
                    .orderByDesc(Dish::getAvgScore).orderByDesc(Dish::getId);
            case "new" -> wrapper.orderByDesc(Dish::getCreateTime).orderByDesc(Dish::getId);
            default -> wrapper.gt(Dish::getReviewCount, 0).orderByDesc(Dish::getAvgScore)
                    .orderByDesc(Dish::getReviewCount).orderByDesc(Dish::getId);
        }
        wrapper.last("LIMIT " + size);
        return assembler.toVOList(dishMapper.selectList(wrapper));
    }

    /**
     * 筛选字典：食堂、餐类、标签、辣度、价格区间。
     */
    public Map<String, Object> filters() {
        Map<String, Object> result = new LinkedHashMap<>();

        List<CanteenVO> canteens = canteenService.listPublic();
        result.put("canteens", canteens.stream()
                .map(c -> Map.of("id", c.id(), "name", c.name())).toList());

        List<String> categories = dishMapper.selectList(Wrappers.<Dish>lambdaQuery()
                        .select(Dish::getCategory).eq(Dish::getStatus, 1).isNotNull(Dish::getCategory))
                .stream().map(Dish::getCategory).filter(StringUtils::hasText).distinct().toList();
        result.put("categories", categories.isEmpty() ? DEFAULT_CATEGORIES : categories);

        List<TagVO> tags = tagMapper.selectList(Wrappers.<Tag>lambdaQuery()
                        .eq(Tag::getStatus, 1).orderByAsc(Tag::getType).orderByAsc(Tag::getSort).orderByAsc(Tag::getId))
                .stream().map(TagVO::from).toList();
        result.put("tags", tags);

        result.put("spicyLevels", List.of(
                Map.of("value", 0, "label", "不辣"),
                Map.of("value", 1, "label", "微辣"),
                Map.of("value", 2, "label", "中辣"),
                Map.of("value", 3, "label", "重辣")));

        List<Dish> onSale = dishMapper.selectList(Wrappers.<Dish>lambdaQuery()
                .select(Dish::getPrice).eq(Dish::getStatus, 1));
        BigDecimal min = onSale.stream().map(Dish::getPrice).filter(Objects::nonNull)
                .min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        BigDecimal max = onSale.stream().map(Dish::getPrice).filter(Objects::nonNull)
                .max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        Map<String, Object> priceRange = new LinkedHashMap<>();
        priceRange.put("min", min);
        priceRange.put("max", max);
        result.put("priceRange", priceRange);

        return result;
    }

    /**
     * 解析逗号分隔的 ID 列表，非法片段忽略。
     */
    public static List<Long> parseIds(String csv) {
        if (!StringUtils.hasText(csv)) {
            return new ArrayList<>();
        }
        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty() && s.chars().allMatch(Character::isDigit))
                .map(Long::valueOf)
                .distinct()
                .collect(Collectors.toList());
    }
}