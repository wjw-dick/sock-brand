package com.sockbrand.common.lock;

import com.sockbrand.common.api.BizException;
import com.sockbrand.common.api.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * 分布式锁门面：Redis SET NX PX 优先，本地 ReentrantLock 降级。
 */
@Slf4j
@Component
public class LockService {

    private final StringRedisTemplate redis;
    private final boolean redisEnabled;
    private final Map<String, ReentrantLock> localLocks = new ConcurrentHashMap<>();

    public LockService(@Value("${app.cache.redis-enabled:false}") boolean redisEnabled,
                       StringRedisTemplate redis) {
        this.redisEnabled = redisEnabled;
        this.redis = redis;
    }

    public <T> T execute(String key, long waitMillis, long leaseMillis, Supplier<T> action) {
        String lockKey = "lock:" + key;
        if (redisEnabled) {
            String value = UUID.randomUUID().toString();
            long deadline = System.currentTimeMillis() + waitMillis;
            do {
                Boolean ok = redis.opsForValue().setIfAbsent(lockKey, value, Duration.ofMillis(leaseMillis));
                if (Boolean.TRUE.equals(ok)) {
                    try {
                        return action.get();
                    } finally {
                        if (value.equals(redis.opsForValue().get(lockKey))) {
                            redis.delete(lockKey);
                        }
                    }
                }
                sleep(50);
            } while (System.currentTimeMillis() < deadline);
            throw new BizException(ErrorCode.SYSTEM_ERROR, "操作繁忙，请稍后重试");
        }
        ReentrantLock lock = localLocks.computeIfAbsent(lockKey, k -> new ReentrantLock());
        try {
            if (!lock.tryLock(waitMillis, TimeUnit.MILLISECONDS)) {
                throw new BizException(ErrorCode.SYSTEM_ERROR, "操作繁忙，请稍后重试");
            }
            return action.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BizException(ErrorCode.SYSTEM_ERROR, "操作被中断");
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    private void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
