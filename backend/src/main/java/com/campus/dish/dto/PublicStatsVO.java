package com.campus.dish.dto;

import java.math.BigDecimal;

/**
 * 公开的平台概览数字（首页、登录页展示用，无需登录）。
 */
public record PublicStatsVO(
        long canteenCount,
        long stallCount,
        long dishCount,
        long userCount,
        long reviewCount,
        BigDecimal avgScore,
        double goodRate
) {
}