package com.sockbrand.common.audit;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sockbrand.common.context.LoginUser;
import com.sockbrand.common.context.TenantContext;
import com.sockbrand.common.context.UserContext;
import com.sockbrand.modules.platform.entity.PlatformAudit;
import com.sockbrand.modules.platform.mapper.PlatformAuditMapper;
import com.sockbrand.modules.system.entity.SysAuditLog;
import com.sockbrand.modules.system.mapper.SysAuditLogMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class AuditAspect {

    private final SysAuditLogMapper auditLogMapper;
    private final PlatformAuditMapper platformAuditMapper;
    private final ObjectMapper objectMapper;

    @Around("@annotation(audit)")
    public Object record(ProceedingJoinPoint pjp, Audit audit) throws Throwable {
        long start = System.currentTimeMillis();
        boolean success = true;
        String result = "SUCCESS";
        try {
            return pjp.proceed();
        } catch (Throwable e) {
            success = false;
            result = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            throw e;
        } finally {
            try {
                save(audit, result, success, System.currentTimeMillis() - start, pjp.getArgs());
            } catch (Exception e) {
                log.warn("写审计日志失败: {}", e.getMessage());
            }
        }
    }

    private void save(Audit audit, String result, boolean success, long cost, Object[] args) {
        LoginUser user = UserContext.get();
        if (user == null) {
            return;
        }
        String detail = safeArgs(args);
        HttpServletRequest request = currentRequest();
        String ip = request == null ? "" : clientIp(request);
        String ua = request == null ? "" : String.valueOf(request.getHeader("User-Agent"));
        if ("PLATFORM".equals(user.getUserType())) {
            PlatformAudit a = new PlatformAudit();
            a.setOperatorId(user.getUserId());
            a.setOperatorName(user.getUsername());
            a.setAction(audit.module() + "-" + audit.action());
            a.setTarget(detail.length() > 200 ? detail.substring(0, 200) : detail);
            a.setResult(success ? "SUCCESS" : "FAIL");
            a.setDetail(success ? result : result.length() > 500 ? result.substring(0, 500) : result);
            a.setIp(ip);
            a.setUserAgent(ua);
            a.setTenantId(user.getTenantId());
            platformAuditMapper.insert(a);
        } else if ("TENANT".equals(user.getUserType())) {
            SysAuditLog a = new SysAuditLog();
            a.setUserId(user.getUserId());
            a.setUsername(user.getUsername());
            a.setModule(audit.module());
            a.setAction(audit.action());
            a.setTarget(detail.length() > 500 ? detail.substring(0, 500) : detail);
            a.setResult(success ? "SUCCESS" : "FAIL");
            a.setDetail(result.length() > 1000 ? result.substring(0, 1000) : result);
            a.setIp(ip);
            a.setUserAgent(ua);
            a.setCostMs(cost);
            a.setTenantId(TenantContext.getTenantId());
            auditLogMapper.insert(a);
        }
    }

    private String safeArgs(Object[] args) {
        if (args == null || args.length == 0) {
            return "";
        }
        List<Object> list = new ArrayList<>();
        for (Object a : args) {
            if (a instanceof MultipartFile || a instanceof HttpServletRequest) {
                continue;
            }
            list.add(a);
        }
        try {
            String json = objectMapper.writeValueAsString(list);
            return json.replaceAll("(?i)(\"(password|secret|appSecret|accessKey|token|aesKey)\"\\s*:\\s*)\"[^\"]*\"", "$1\"***\"");
        } catch (Exception e) {
            return "";
        }
    }

    private HttpServletRequest currentRequest() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attrs == null ? null : attrs.getRequest();
    }

    private String clientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isBlank()) {
            ip = request.getRemoteAddr();
        }
        return ip.split(",")[0].trim();
    }
}
