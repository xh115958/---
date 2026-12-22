package com.campus.dish.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StallRequest(
        @NotNull(message = "请选择所属食堂")
        Long canteenId,

        Long ownerId,

        @NotBlank(message = "请输入窗口名称")
        @Size(max = 50, message = "窗口名称最多 50 个字符")
        String name,

        @Size(max = 255, message = "简介最多 255 个字符")
        String description,

        @Size(max = 255, message = "封面图地址过长")
        String coverImg,

        @Min(value = 0, message = "状态只能为 0 或 1")
        @Max(value = 1, message = "状态只能为 0 或 1")
        Integer status
) {
}