package com.campus.dish.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 通用的 0/1 状态切换请求（上架/下架、启用/禁用）。
 */
public record StatusRequest(
        @NotNull(message = "请提供状态")
        @Min(value = 0, message = "状态只能为 0 或 1")
        @Max(value = 1, message = "状态只能为 0 或 1")
        Integer status
) {
}