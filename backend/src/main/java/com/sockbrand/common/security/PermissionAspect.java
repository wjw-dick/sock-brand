package com.sockbrand.common.security;

import com.sockbrand.common.api.BizException;
import com.sockbrand.common.api.ErrorCode;
import com.sockbrand.common.context.UserContext;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Set;

@Aspect
@Component
public class PermissionAspect {

    @Around("@annotation(com.sockbrand.common.security.RequiresRole) || @within(com.sockbrand.common.security.RequiresRole)")
    public Object check(ProceedingJoinPoint pjp) throws Throwable {
        Method method = ((MethodSignature) pjp.getSignature()).getMethod();
        RequiresRole ann = method.getAnnotation(RequiresRole.class);
        if (ann == null) {
            ann = pjp.getTarget().getClass().getAnnotation(RequiresRole.class);
        }
        if (ann != null) {
            Set<String> roles = UserContext.getRoles();
            if (roles.contains("TENANT_ADMIN") || roles.contains("PLATFORM_SUPER")) {
                return pjp.proceed();
            }
            boolean ok = ann.anyMatch()
                    ? Arrays.stream(ann.value()).anyMatch(roles::contains)
                    : Arrays.stream(ann.value()).allMatch(roles::contains);
            if (!ok) {
                throw new BizException(ErrorCode.FORBIDDEN);
            }
        }
        return pjp.proceed();
    }
}
