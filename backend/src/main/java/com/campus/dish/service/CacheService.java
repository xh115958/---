package com.campus.dish.service;

import com.campus.dish.dto.CacheStatusVO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 统一缓存服务：优先使用 Redis（StringRedisTemplate + JSON 序列化），
 * Redis 连接失败时自动降级为本地 ConcurrentHashMap，保证开发环境没有 Redis 也能运行。
 * 缓存内容：公开统计、食堂列表、相似菜品、RBAC 权限集合等读多写少数据。
 */
@Service
public class CacheService {

    private static final Logger log = LoggerFactory.getLogger(CacheService.class);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final boolean enabled;

    private final Map<String, LocalEntry> local = new ConcurrentHashMap<>();
    private final AtomicLong hits = new AtomicLong();
    private final AtomicLong misses = new AtomicLong();
    private final AtomicLong redisFailures = new AtomicLong();

    private volatile boolean redisAvailable = false;
    private volatile long lastPingAt = 0L;

    private record LocalEntry(String json, long expireAt) {
        boolean expired() {
            return expireAt > 0 && System.currentTimeMillis() > expireAt;
        }
    }

    public CacheService(StringRedisTemplate redisTemplate,
                        ObjectMapper objectMapper,
                        @Value("${app.cache.enabled:true}") boolean enabled) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.enabled = enabled;
    }

    public <T> T get(String key, Class<T> type) {
        if (!enabled) {
            return null;
        }
        String json = readRaw(key);
        if (!StringUtils.hasText(json)) {
            misses.incrementAndGet();
            return null;
        }
        try {
            T value = objectMapper.readValue(json, type);
            hits.incrementAndGet();
            return value;
        } catch (Exception e) {
            log.warn("缓存反序列化失败 key={}: {}", key, e.getMessage());
            evict(key);
            misses.incrementAndGet();
            return null;
        }
    }

    public <T> T get(String key, TypeReference<T> typeRef) {
        if (!enabled) {
            return null;
        }
        String json = readRaw(key);
        if (!StringUtils.hasText(json)) {
            misses.incrementAndGet();
            return null;
        }
        try {
            T value = objectMapper.readValue(json, typeRef);
            hits.incrementAndGet();
            return value;
        } catch (Exception e) {
            log.warn("缓存反序列化失败 key={}: {}", key, e.getMessage());
            evict(key);
            misses.incrementAndGet();
            return null;
        }
    }

    public void put(String key, Object value, Duration ttl) {
        if (!enabled || value == null) {
            return;
        }
        try {
            String json = objectMapper.writeValueAsString(value);
            long expireAt = ttl == null || ttl.isZero() ? 0 : System.currentTimeMillis() + ttl.toMillis();
            local.put(key, new LocalEntry(json, expireAt));
            if (useRedis()) {
                try {
                    if (ttl == null || ttl.isZero()) {
                        redisTemplate.opsForValue().set(key, json);
                    } else {
                        redisTemplate.opsForValue().set(key, json, ttl);
                    }
                } catch (Exception e) {
                    markRedisDown(e);
                }
            }
        } catch (Exception e) {
            log.warn("缓存写入失败 key={}: {}", key, e.getMessage());
        }
    }

    public void evict(String key) {
        local.remove(key);
        if (useRedis()) {
            try {
                redisTemplate.delete(key);
            } catch (Exception e) {
                markRedisDown(e);
            }
        }
    }

    public void evictPrefix(String prefix) {
        local.keySet().removeIf(k -> k.startsWith(prefix));
        if (useRedis()) {
            try {
                Set<String> keys = redisTemplate.keys(prefix + "*");
                if (keys != null && !keys.isEmpty()) {
                    redisTemplate.delete(keys);
                }
            } catch (Exception e) {
                markRedisDown(e);
            }
        }
    }

    public CacheStatusVO status() {
        boolean connected = useRedis();
        long h = hits.get();
        long m = misses.get();
        double rate = (h + m) == 0 ? 0 : Math.round(h * 1000.0 / (h + m)) / 10.0;
        return new CacheStatusVO(connected ? "redis" : "local", enabled, connected, h, m, rate,
                keyCount(connected), redisFailures.get());
    }

    private String readRaw(String key) {
        if (useRedis()) {
            try {
                String value = redisTemplate.opsForValue().get(key);
                if (value != null) {
                    return value;
                }
            } catch (Exception e) {
                markRedisDown(e);
            }
        }
        LocalEntry entry = local.get(key);
        if (entry == null) {
            return null;
        }
        if (entry.expired()) {
            local.remove(key);
            return null;
        }
        return entry.json();
    }

    private boolean useRedis() {
        if (!enabled) {
            return false;
        }
        long now = System.currentTimeMillis();
        if (now - lastPingAt < 5000L) {
            return redisAvailable;
        }
        synchronized (this) {
            if (System.currentTimeMillis() - lastPingAt < 5000L) {
                return redisAvailable;
            }
            lastPingAt = System.currentTimeMillis();
            try {
                String pong = redisTemplate.execute((RedisCallback<String>) connection -> connection.ping());
                redisAvailable = "PONG".equalsIgnoreCase(pong);
            } catch (Exception e) {
                redisAvailable = false;
            }
            return redisAvailable;
        }
    }

    private void markRedisDown(Exception e) {
        redisFailures.incrementAndGet();
        if (redisAvailable) {
            log.warn("Redis 不可用，自动降级为本地缓存：{}", e.getMessage());
        }
        redisAvailable = false;
        lastPingAt = System.currentTimeMillis();
    }

    private long keyCount(boolean connected) {
        if (connected) {
            try {
                Set<String> keys = redisTemplate.keys("*");
                return keys == null ? 0 : keys.size();
            } catch (Exception e) {
                markRedisDown(e);
            }
        }
        local.entrySet().removeIf(e -> e.getValue().expired());
        return local.size();
    }

    /** 仅测试/调试用：列出当前本地缓存 key */
    public List<String> localKeys() {
        return new ArrayList<>(local.keySet());
    }

    /** 保留给外部重置统计（监控页“重置指标”） */
    public void resetMetrics() {
        hits.set(0);
        misses.set(0);
        redisFailures.set(0);
    }

    @SuppressWarnings("unused")
    private long ttlSeconds(String key) {
        if (!useRedis()) {
            return -1;
        }
        Long ttl = redisTemplate.getExpire(key, TimeUnit.SECONDS);
        return ttl == null ? -1 : ttl;
    }
}