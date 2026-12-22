package com.campus.dish.dto;

public record PermissionVO(
        Long id,
        String code,
        String name,
        String module,
        String description,
        Integer sort
) {
}