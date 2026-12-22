package com.campus.dish.dto;

import java.time.LocalDateTime;

public record ReportVO(
        Long id,
        Long userId,
        String reporterName,
        String targetType,
        Long targetId,
        String targetSummary,
        String reason,
        Integer status,
        String handleRemark,
        LocalDateTime createTime,
        LocalDateTime updateTime
) {
}