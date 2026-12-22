package com.campus.dish.dto;

import java.math.BigDecimal;

public record RankingVO(
        Long dishId,
        String name,
        String stallName,
        BigDecimal avgScore,
        Integer reviewCount,
        Integer favoriteCount,
        double heat
) {
}