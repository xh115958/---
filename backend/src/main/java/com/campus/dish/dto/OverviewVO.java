package com.campus.dish.dto;

import java.math.BigDecimal;

public record OverviewVO(
        long userCount,
        long dishCount,
        long reviewCount,
        long pendingReviewCount,
        long pendingReportCount,
        long todayReviewCount,
        long todayNewUserCount,
        BigDecimal avgScore
) {
}