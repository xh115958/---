package com.campus.dish.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record WorkOrderRectifyRequest(
        @NotBlank(message = "整改措施不能为空")
        @Size(max = 1000, message = "整改措施过长")
        String measure
) {
}