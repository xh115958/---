package com.campus.dish.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 管理员审核评价：status 1 通过 / 2 拒绝。
 */
public record ReviewAuditRequest(
        @NotNull(message = "请提供审核结果")
        @Min(value = 1, message = "审核状态只能为 1（通过）或 2（拒绝）")
        @Max(value = 2, message = "审核状态只能为 1（通过）或 2（拒绝）")
        Integer status,

        @Size(max = 200, message = "审核备注最多 200 个字符")
        String auditRemark
) {
}