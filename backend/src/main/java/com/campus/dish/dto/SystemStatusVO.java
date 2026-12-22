package com.campus.dish.dto;

public record SystemStatusVO(
        CacheStatusVO cache,
        String storageType,
        String storageProvider
) {
}