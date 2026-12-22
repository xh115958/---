package com.campus.dish.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * 菜品列表项（列表、收藏、推荐、商家/管理端列表共用）。
 */
public record DishListVO(
        Long id,
        String name,
        BigDecimal price,
        String coverImg,
        String category,
        Integer spicyLevel,
        BigDecimal avgScore,
        Integer reviewCount,
        Integer favoriteCount,
        Integer status,
        Long stallId,
        String stallName,
        Long canteenId,
        String canteenName,
        List<TagVO> tags
) {
}