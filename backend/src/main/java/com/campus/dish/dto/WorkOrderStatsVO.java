package com.campus.dish.dto;

public record WorkOrderStatsVO(
        long total,
        long pending,
        long processing,
        long rectified,
        long confirmed,
        long closed,
        long overdue,
        long escalated
) {
}