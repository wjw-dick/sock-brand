package com.sockbrand.common.util;

import com.sockbrand.common.context.TenantContext;

import java.util.function.Supplier;

public final class TenantScope {
    private TenantScope() {
    }

    public static <T> T run(Long tenantId, Supplier<T> action) {
        Long old = TenantContext.getTenantId();
        String oldCode = TenantContext.getTenantCode();
        try {
            TenantContext.set(tenantId, oldCode);
            return action.get();
        } finally {
            TenantContext.set(old, oldCode);
        }
    }

    public static void run(Long tenantId, Runnable action) {
        run(tenantId, () -> {
            action.run();
            return null;
        });
    }
}
