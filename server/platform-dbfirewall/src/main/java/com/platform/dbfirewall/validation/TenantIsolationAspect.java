package com.platform.dbfirewall.validation;

import com.platform.common.context.TenantContext;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Slf4j
@ConditionalOnProperty(name = "platform.dbfirewall.tenant-validation.enabled", havingValue = "true", matchIfMissing = true)
public class TenantIsolationAspect {

    @Before("execution(* com.platform.repository..*.find*(..)) || " +
            "execution(* com.platform.repository..*.save*(..)) || " +
            "execution(* com.platform.repository..*.delete*(..))")
    public void validateTenantContext(JoinPoint joinPoint) {
        Long tenantId = TenantContext.getTenantId();
        if (tenantId == null) {
            log.warn("Repository method called without tenant context: {}.{}",
                    joinPoint.getSignature().getDeclaringType().getSimpleName(),
                    joinPoint.getSignature().getName());
        }
    }
}
