package com.campus.dish.dto;

public record RecommendTopDishVO(
        Long dishId,
        String dishName,
        long impressions,
        long clicks,
        double ctr
) {
}