package com.campus.dish.dto;

public record RecommendStrategyStatVO(
        String strategy,
        long impressions,
        long clicks,
        double ctr
) {
}