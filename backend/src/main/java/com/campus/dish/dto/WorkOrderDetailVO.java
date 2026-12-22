package com.campus.dish.dto;

import java.util.List;

public record WorkOrderDetailVO(
        WorkOrderVO order,
        List<WorkOrderLogVO> logs
) {
}