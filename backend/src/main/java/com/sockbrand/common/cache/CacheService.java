package com.sockbrand.common.cache;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * 缓存门面：生产用 Redis（key 规范 tenant:{id}:*），本地无 Redis 时降级内存。
 */
@Slf4j
@Component
public class CacheService {

    private final StringRedisTemplate redis;
    private final boolean redisEnabled;
    private final Map<String, Entry> local = new ConcurrentHashMap<>();

    public CacheService(@Value("${app.cache.redis-enabled:false}") boolean redisEnabled,
                        StringRedisTemplate redis) {
        this.redisEnabled = redisEnabled;
        this.redis = redis;
    }

    public void set(String key, String value, long ttlSeconds) {
        if (redisEnabled) {
            try {
                redis.opsForValue().set(key, value, ttlSeconds, TimeUnit.SECONDS);
                return;
            } catch (Exception e) {
                log.warn("Redis 不可用，降级本地缓存: {}", e.getMessage());
            }
        }
        local.put(key, new Entry(value, System.currentTimeMillis() + ttlSeconds * 1000));
    }

    public String get(String key) {
        if (redisEnabled) {
            try {
                return redis.opsForValue().get(key);
            } catch (Exception e) {
                log.warn("Redis 不可用，降级本地缓存: {}", e.getMessage());
            }
        }
        Entry e = local.get(key);
        if (e == null) {
            return null;
        }
        if (e.expireAt < System.currentTimeMillis()) {
            local.remove(key);
            return null;
        }
        return e.value;
    }

    public void delete(String key) {
        if (redisEnabled) {
            try {
                redis.delete(key);
            } catch (Exception ignored) {
            }
        }
        local.remove(key);
    }

    public long increment(String key, long ttlSeconds) {
        if (redisEnabled) {
            try {
                Long v = redis.opsForValue().increment(key);
                if (v != null && v == 1L) {
                    redis.expire(key, ttlSeconds, TimeUnit.SECONDS);
                }
                return v == null ? 0 : v;
            } catch (Exception e) {
                log.warn("Redis 不可用，降级本地计数: {}", e.getMessage());
            }
        }
        Entry e = local.compute(key, (k, old) -> {
            if (old == null || old.expireAt < System.currentTimeMillis()) {
                return new Entry("1", System.currentTimeMillis() + ttlSeconds * 1000);
            }
            long n = Long.parseLong(old.value) + 1;
            return new Entry(String.valueOf(n), old.expireAt);
        });
        return Long.parseLong(e.value);
    }

    private record Entry(String value, long expireAt) {
    }
}
