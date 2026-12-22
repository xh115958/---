package com.campus.dish.dto;

import java.util.List;

public record RoleVO(
        Long id,
        String code,
        String name,
        String description,
        String dataScope,
        Integer builtin,
        Integer status,
        long userCount,
        List<String> permissionCodes
) {
}