package com.platform.dbfirewall.audit;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Slf4j
@RequiredArgsConstructor
@ConditionalOnProperty(name = "platform.dbfirewall.slow-query.enabled", havingValue = "true", matchIfMissing = true)
public class QueryAuditAspect {

    private final SlowQueryProperties properties;

    @Around("execution(* com.platform.repository..*.*(..))")
    public Object auditQuery(ProceedingJoinPoint joinPoint) throws Throwable {
        long start = System.currentTimeMillis();
        try {
            return joinPoint.proceed();
        } finally {
            long elapsed = System.currentTimeMillis() - start;
            String method = joinPoint.getSignature().getDeclaringType().getSimpleName() + "."
                    + joinPoint.getSignature().getName();

            if (elapsed > properties.getThresholdMs()) {
                log.warn("SLOW QUERY [{}ms]: {}", elapsed, method);
            } else if (log.isDebugEnabled()) {
                log.debug("Query [{}ms]: {}", elapsed, method);
            }
        }
    }
}
