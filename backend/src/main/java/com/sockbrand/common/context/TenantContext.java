package com.sockbrand.common.context;

import com.sockbrand.common.api.BizException;
import com.sockbrand.common.api.ErrorCode;

public class TenantContext {
    private static final ThreadLocal<Long> TENANT_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> TENANT_CODE = new ThreadLocal<>();

    public static void set(Long tenantId, String tenantCode) {
        TENANT_ID.set(tenantId);
        TENANT_CODE.set(tenantCode);
    }

    public static Long getTenantId() {
        Long id = TENANT_ID.get();
        return id == null ? 0L : id;
    }

    public static Long requireTenantId() {
        Long id = TENANT_ID.get();
        if (id == null || id <= 0) {
            throw new BizException(ErrorCode.AUTH_REQUIRED, "缺少租户上下文");
        }
        return id;
    }

    public static String getTenantCode() {
        return TENANT_CODE.get();
    }

    public static void clear() {
        TENANT_ID.remove();
        TENANT_CODE.remove();
    }
}
