package com.campus.dish.dto;

import java.util.List;

/**
 * 推荐埋点评估看板：曝光 → 点击 → CTR，按策略、按天、按菜品多维拆解。
 * ctr 统一为百分比（0-100，保留 1 位小数）。
 */
public record RecommendAnalyticsVO(
        long impressionCount,
        long clickCount,
        double ctr,
        long feedbackCount,
        long dislikeCount,
        long userCount,
        List<RecommendStrategyStatVO> strategies,
        List<RecommendDailyVO> trend,
        List<RecommendTopDishVO> topDishes
) {
}