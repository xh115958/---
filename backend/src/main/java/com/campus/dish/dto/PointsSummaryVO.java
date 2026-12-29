package com.campus.dish.dto;

/**
 * 我的美食积分概览：余额、累计获得/消耗、等级与升级进度。
 */
public record PointsSummaryVO(
        Integer balance,
        Integer totalEarned,
        Integer totalSpent,
        Integer level,
        String levelName,
        String nextLevelName,
        Integer nextLevelAt,
        Integer levelProgress
) {
}