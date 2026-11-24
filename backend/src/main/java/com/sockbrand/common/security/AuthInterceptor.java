package com.sockbrand.common.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sockbrand.common.api.BizException;
import com.sockbrand.common.api.ErrorCode;
import com.sockbrand.common.context.LoginUser;
import com.sockbrand.common.context.TenantContext;
import com.sockbrand.common.context.UserContext;
import com.sockbrand.modules.platform.entity.PlatformAudit;
import com.sockbrand.modules.platform.entity.PlatformTenant;
import com.sockbrand.modules.platform.mapper.PlatformAuditMapper;
import com.sockbrand.modules.platform.mapper.PlatformTenantMapper;
import com.sockbrand.modules.system.entity.SysAuditLog;
import com.sockbrand.modules.system.mapper.SysAuditLogMapper;
import io.jsonwebtoken.ExpiredJwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Set;

@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final PlatformTenantMapper tenantMapper;
    private final SysAuditLogMapper sysAuditLogMapper;
    private final PlatformAuditMapper platformAuditMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String path = request.getRequestURI();
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            try {
                LoginUser user = jwtUtil.parse(token.substring(7));
                UserContext.set(user);
                TenantContext.set(user.getTenantId(), null);
            } catch (ExpiredJwtException e) {
                throw new BizException(ErrorCode.TOKEN_EXPIRED);
            } catch (Exception e) {
                throw new BizException(ErrorCode.AUTH_REQUIRED);
            }
        }

        String tenantCode = request.getHeader("X-Tenant-Code");
        if (tenantCode == null || tenantCode.isBlank()) {
            tenantCode = request.getParameter("tenantCode");
        }
        LoginUser user = UserContext.get();

        if (path.startsWith("/api/v1/platform/")) {
            if (user == null || !"PLATFORM".equals(user.getUserType())) {
                deny(request, ErrorCode.FORBIDDEN, "平台端账号无权访问租户接口");
            }
        } else if (path.startsWith("/api/v1/tenant/") || path.startsWith("/api/v1/channel/")
                || path.startsWith("/api/v1/supplier/")) {
            if (user == null) {
                throw new BizException(ErrorCode.AUTH_REQUIRED);
            }
            if (!"TENANT".equals(user.getUserType())) {
                deny(request, ErrorCode.FORBIDDEN, "平台账号无权访问租户业务接口");
            }
            TenantContext.set(user.getTenantId(), null);
        } else if (path.startsWith("/api/v1/mall/") || path.startsWith("/api/v1/member/")) {
            if (path.startsWith("/api/v1/mall/public/")) {
                resolveTenant(tenantCode);
            } else if (user == null || !"MEMBER".equals(user.getUserType())) {
                throw new BizException(ErrorCode.AUTH_REQUIRED);
            }
        } else if (path.startsWith("/api/v1/portal/") || path.startsWith("/api/v1/open/")) {
            resolveTenant(tenantCode);
        }

        if (user != null && "TENANT".equals(user.getUserType()) && user.getTenantId() != null && user.getTenantId() > 0) {
            checkLifecycle(user.getTenantId(), request.getMethod());
            if (tenantCode == null || tenantCode.isBlank()) {
                TenantContext.set(user.getTenantId(), null);
            }
        }
        if (user != null && "MEMBER".equals(user.getUserType()) && user.getTenantId() != null) {
            checkLifecycle(user.getTenantId(), request.getMethod());
        }
        return true;
    }

    private void resolveTenant(String tenantCode) {
        String code = (tenantCode == null || tenantCode.isBlank()) ? "demo" : tenantCode;
        PlatformTenant tenant = tenantMapper.selectOne(new LambdaQueryWrapper<PlatformTenant>()
                .eq(PlatformTenant::getTenantCode, code).last("limit 1"));
        if (tenant == null) {
            throw new BizException(ErrorCode.PLATFORM_TENANT_NOT_FOUND);
        }
        TenantContext.set(tenant.getId(), tenant.getTenantCode());
        checkLifecycle(tenant.getId(), "GET");
    }

    private void checkLifecycle(Long tenantId, String method) {
        PlatformTenant tenant = tenantMapper.selectById(tenantId);
        if (tenant == null) {
            throw new BizException(ErrorCode.PLATFORM_TENANT_NOT_FOUND);
        }
        TenantContext.set(tenant.getId(), tenant.getTenantCode());
        String status = tenant.getStatus();
        if ("suspended".equals(status) || "expired".equals(status)) {
            throw new BizException(ErrorCode.PLATFORM_TENANT_DISABLED);
        }
        if ("overdue".equals(status) && !"GET".equalsIgnoreCase(method)) {
            throw new BizException(ErrorCode.PLATFORM_TENANT_OVERDUE);
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        TenantContext.clear();
        UserContext.clear();
    }

    /**
     * 越权访问统一 403，并写入安全审计（租户侧写 sys_audit_log，平台侧写 platform_audit）。
     */
    private void deny(HttpServletRequest request, ErrorCode errorCode, String message) {
        try {
            LoginUser user = UserContext.get();
            String ip = request.getHeader("X-Forwarded-For");
            if (ip == null || ip.isBlank()) {
                ip = request.getRemoteAddr();
            }
            String ua = request.getHeader("User-Agent");
            String target = request.getMethod() + " " + request.getRequestURI();
            if (user != null && "TENANT".equals(user.getUserType())) {
                SysAuditLog audit = new SysAuditLog();
                audit.setUserId(user.getUserId());
                audit.setUsername(user.getUsername());
                audit.setModule("安全");
                audit.setAction("越权访问拦截");
                audit.setTarget(target.length() > 500 ? target.substring(0, 500) : target);
                audit.setResult("FAIL");
                audit.setDetail(message);
                audit.setIp(ip);
                audit.setUserAgent(ua);
                audit.setTenantId(user.getTenantId());
                sysAuditLogMapper.insert(audit);
            } else if (user != null && "PLATFORM".equals(user.getUserType())) {
                PlatformAudit audit = new PlatformAudit();
                audit.setOperatorId(user.getUserId());
                audit.setOperatorName(user.getUsername());
                audit.setAction("越权访问拦截");
                audit.setTarget(target.length() > 200 ? target.substring(0, 200) : target);
                audit.setResult("FAIL");
                audit.setDetail(message);
                audit.setIp(ip);
                audit.setUserAgent(ua);
                platformAuditMapper.insert(audit);
            }
        } catch (Exception ignored) {
            // 审计失败不阻断主流程
        }
        throw new BizException(errorCode, message);
    }
}
