package com.platform.service.aspect;

import com.platform.common.annotation.RequireFeature;
import com.platform.common.exception.LicenseException;
import com.platform.service.enterprise.LicenseService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * AOP Aspect for automatic license feature enforcement.
 * Intercepts methods annotated with @RequireFeature and verifies license permissions.
 */
@Aspect
@Component
@Slf4j
@RequiredArgsConstructor
@ConditionalOnProperty(name = "platform.license.enforcement.enabled", havingValue = "true", matchIfMissing = true)
public class LicenseEnforcementAspect {

    private final LicenseService licenseService;

    /**
     * Enforces record quota limits on RecordService.create() and RecordService.update()
     */
    @Around("execution(* com.platform.service.data.RecordService.create(..)) || " +
            "execution(* com.platform.service.data.RecordService.update(..))")
    public Object enforceRecordQuota(ProceedingJoinPoint joinPoint) throws Throwable {
        if (!licenseService.isFeatureEnabled("UNLIMITED_RECORDS")) {
            Long remaining = licenseService.getRemainingQuota("MAX_RECORDS");
            if (remaining != null && remaining <= 0) {
                String method = joinPoint.getSignature().getName();
                log.warn("Record quota exceeded. Operation: {}", method);
                throw new LicenseException("Record quota exceeded. Upgrade your plan to create more records.");
            }
        }
        return joinPoint.proceed();
    }

    /**
     * Enforces storage quota limits on DocumentService.upload()
     */
    @Around("execution(* com.platform.service.document.DocumentService.upload(..))")
    public Object enforceStorageQuota(ProceedingJoinPoint joinPoint) throws Throwable {
        if (!licenseService.checkStorageQuota()) {
            log.warn("Storage quota exceeded");
            throw new LicenseException("Storage quota exceeded. Upgrade your plan to upload more files.");
        }
        return joinPoint.proceed();
    }

    /**
     * Enforces feature-level access control for methods annotated with @RequireFeature
     */
    @Around("@annotation(com.platform.common.annotation.RequireFeature)")
    public Object enforceFeature(ProceedingJoinPoint joinPoint) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        RequireFeature annotation = signature.getMethod().getAnnotation(RequireFeature.class);
        String featureCode = annotation.value();

        if (!licenseService.isFeatureEnabled(featureCode)) {
            String method = signature.getDeclaringType().getSimpleName() + "." + signature.getName();
            log.warn("Feature not available. Method: {}, featureCode: {}", method, featureCode);
            throw new LicenseException("Feature not available: " + featureCode + ". Upgrade your plan to access this feature.");
        }

        log.debug("Feature check passed: {}", featureCode);
        return joinPoint.proceed();
    }
}
