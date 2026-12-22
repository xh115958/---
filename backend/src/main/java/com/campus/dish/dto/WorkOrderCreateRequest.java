package com.campus.dish.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record WorkOrderCreateRequest(
        @NotBlank(message = "工单标题不能为空")
        @Size(max = 120, message = "标题过长")
        String title,

        String type,
        String severity,

        @NotNull(message = "缺少所属食堂")
        Long canteenId,

        Long stallId,
        Long dishId,

        @NotBlank(message = "问题描述不能为空")
        @Size(max = 1000, message = "问题描述过长")
        String description,

        Long assigneeId,
        LocalDateTime deadline
) {
}