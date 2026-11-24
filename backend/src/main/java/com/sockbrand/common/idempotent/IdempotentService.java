package com.sockbrand.common.idempotent;

import com.sockbrand.common.api.BizException;
import com.sockbrand.common.api.ErrorCode;
import com.sockbrand.common.cache.CacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class IdempotentService {

    private final CacheService cacheService;

    public void check(String scene, String key) {
        if (key == null || key.isBlank()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "缺少幂等键");
        }
        String cacheKey = "idem:" + scene + ":" + key;
        String old = cacheService.get(cacheKey);
        if (old != null) {
            throw new BizException(ErrorCode.ORDER_IDEMPOTENT);
        }
        cacheService.set(cacheKey, "1", 600);
    }
}
