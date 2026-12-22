package com.campus.dish.dto;

import java.math.BigDecimal;

/**
 * 管理端看板：各食堂满意度（按已通过评价的口味 / 性价比 / 卫生平均分聚合）。
 */
public record CanteenSatisfactionVO(
        Long canteenId,
        String name,
        long dishCount,
        long reviewCount,
        BigDecimal avgScore,
        BigDecimal avgTaste,
        BigDecimal avgPrice,
        BigDecimal avgHygiene,
        double goodRate
) {
}