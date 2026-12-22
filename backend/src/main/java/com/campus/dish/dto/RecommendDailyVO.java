package com.campus.dish.dto;

public record RecommendDailyVO(
        String date,
        long impressions,
        long clicks,
        double ctr
) {
}