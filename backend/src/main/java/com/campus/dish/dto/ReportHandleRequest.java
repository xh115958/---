package com.campus.dish.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 管理员处理举报：status 1 已处理 / 2 已驳回。
 */
public record ReportHandleRequest(
        @NotNull(message = "请提供处理结果")
        @Min(value = 1, message = "处理状态只能为 1（已处理）或 2（已驳回）")
        @Max(value = 2, message = "处理状态只能为 1（已处理）或 2（已驳回）")
        Integer status,

        @Size(max = 200, message = "处理备注最多 200 个字符")
        String handleRemark
) {
}