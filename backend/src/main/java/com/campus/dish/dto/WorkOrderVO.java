package com.campus.dish.dto;

import java.time.LocalDateTime;

public record WorkOrderVO(
        Long id,
        String orderNo,
        String title,
        String type,
        String source,
        Long sourceId,
        Long canteenId,
        String canteenName,
        Long stallId,
        String stallName,
        Long dishId,
        String dishName,
        String description,
        String severity,
        String status,
        Long assigneeId,
        Long handlerId,
        String handlerName,
        LocalDateTime deadline,
        String measure,
        String resultRemark,
        Integer escalateLevel,
        Integer escalated,
        boolean overdue,
        Long createdBy,
        String creatorName,
        LocalDateTime createTime,
        LocalDateTime updateTime,
        LocalDateTime handledAt,
        LocalDateTime closedAt
) {
}