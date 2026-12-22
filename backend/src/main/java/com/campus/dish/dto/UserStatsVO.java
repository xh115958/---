package com.campus.dish.dto;

import java.math.BigDecimal;

public record UserStatsVO(
        long reviewCount,
        long approvedCount,
        long favoriteCount,
        BigDecimal avgScoreGiven,
        long likeReceived
) {
}