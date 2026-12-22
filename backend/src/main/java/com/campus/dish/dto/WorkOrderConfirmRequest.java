package com.campus.dish.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record WorkOrderConfirmRequest(
        @NotNull(message = "请指定验收结果")
        Boolean accepted,

        @Size(max = 500, message = "备注过长")
        String remark
) {
}