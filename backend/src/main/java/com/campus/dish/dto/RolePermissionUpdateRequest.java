package com.campus.dish.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;

public record RolePermissionUpdateRequest(
        @NotNull(message = "permissionCodes 不能为空")
        List<String> permissionCodes
) {
}