package com.campus.dish.dto;

import java.time.LocalDateTime;

public record WorkOrderLogVO(
        Long id,
        String action,
        String fromStatus,
        String toStatus,
        Long operatorId,
        String operatorName,
        String remark,
        LocalDateTime createTime
) {
}