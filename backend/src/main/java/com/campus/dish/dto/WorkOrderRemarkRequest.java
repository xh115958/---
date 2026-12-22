package com.campus.dish.dto;

import jakarta.validation.constraints.Size;

public record WorkOrderRemarkRequest(
        @Size(max = 500, message = "备注过长")
        String remark
) {
}