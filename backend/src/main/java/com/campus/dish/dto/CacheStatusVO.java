package com.campus.dish.dto;

/**
 * 缓存运行状态：provider = redis | local。Redis 不可用时自动降级为本地内存缓存。
 */
public record CacheStatusVO(
        String provider,
        boolean enabled,
        boolean redisConnected,
        long hits,
        long misses,
        double hitRate,
        long keys,
        long redisFailures
) {
}