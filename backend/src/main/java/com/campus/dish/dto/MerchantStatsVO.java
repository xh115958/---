package com.campus.dish.dto;

import java.math.BigDecimal;
import java.util.List;

public record MerchantStatsVO(
        double goodRate,
        BigDecimal avgScore,
        long reviewCount,
        long dishCount,
        long onSaleCount,
        List<DishListVO> topDishes
) {
}