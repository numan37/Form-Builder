package com.formbuilder.cache;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class ListCacheService {
    private final StringRedisTemplate redis;

    public ListCacheService(StringRedisTemplate redis) { this.redis = redis; }

    public String get(String tenantId, String viewKey) {
        return redis.opsForValue().get(cacheKey(tenantId, viewKey));
    }

    public void put(String tenantId, String viewKey, String json, Duration ttl) {
        redis.opsForValue().set(cacheKey(tenantId, viewKey), json, ttl);
    }

    public void evict(String tenantId) {
        var keys = redis.keys("list:" + tenantId + ":*");
        if (keys != null && !keys.isEmpty()) redis.delete(keys);
    }

    private String cacheKey(String tenantId, String viewKey) {
        return "list:" + tenantId + ":" + viewKey;
    }
}
