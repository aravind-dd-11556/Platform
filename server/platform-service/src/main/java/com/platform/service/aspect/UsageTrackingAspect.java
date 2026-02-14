package com.platform.service.aspect;

import com.platform.common.context.TenantContext;
import com.platform.service.enterprise.LicenseService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * AOP Aspect for tracking license usage metrics.
 * Collects API calls, storage, and user activity for billing purposes.
 */
@Aspect
@Component
@Slf4j
@RequiredArgsConstructor
@ConditionalOnProperty(name = "platform.license.tracking.enabled", havingValue = "true", matchIfMissing = true)
public class UsageTrackingAspect {

    private final LicenseService licenseService;

    // In-memory counters per tenant
    private final Map<Long, AtomicLong> apiCallCounters = new ConcurrentHashMap<>();
    private final Map<Long, AtomicInteger> recordsCreatedCounters = new ConcurrentHashMap<>();
    private final Map<Long, AtomicInteger> recordsUpdatedCounters = new ConcurrentHashMap<>();

    /**
     * Track API calls to all REST controllers
     */
    @Around("within(@org.springframework.web.bind.annotation.RestController *)")
    public Object trackApiCall(ProceedingJoinPoint joinPoint) throws Throwable {
        Long tenantId = TenantContext.getTenantId();
        if (tenantId != null) {
            apiCallCounters.computeIfAbsent(tenantId, k -> new AtomicLong()).incrementAndGet();
        }
        return joinPoint.proceed();
    }

    /**
     * Track record creation operations
     */
    @Around("execution(* com.platform.service.data.RecordService.create(..))")
    public Object trackRecordCreation(ProceedingJoinPoint joinPoint) throws Throwable {
        Long tenantId = TenantContext.getTenantId();
        Object result = joinPoint.proceed();

        if (tenantId != null && result != null) {
            recordsCreatedCounters.computeIfAbsent(tenantId, k -> new AtomicInteger()).incrementAndGet();
        }

        return result;
    }

    /**
     * Track record update operations
     */
    @Around("execution(* com.platform.service.data.RecordService.update(..))")
    public Object trackRecordUpdate(ProceedingJoinPoint joinPoint) throws Throwable {
        Long tenantId = TenantContext.getTenantId();
        Object result = joinPoint.proceed();

        if (tenantId != null && result != null) {
            recordsUpdatedCounters.computeIfAbsent(tenantId, k -> new AtomicInteger()).incrementAndGet();
        }

        return result;
    }

    /**
     * Flush metrics to database hourly
     */
    @Scheduled(cron = "0 0 * * * *") // Every hour at minute 0
    public void flushMetrics() {
        LocalDate today = LocalDate.now();
        int tenantCount = 0;

        log.info("Flushing usage metrics to database...");

        // Flush API call metrics
        apiCallCounters.forEach((tenantId, counter) -> {
            long apiCalls = counter.getAndSet(0);
            int recordsCreated = recordsCreatedCounters.getOrDefault(tenantId, new AtomicInteger()).getAndSet(0);
            int recordsUpdated = recordsUpdatedCounters.getOrDefault(tenantId, new AtomicInteger()).getAndSet(0);

            if (apiCalls > 0 || recordsCreated > 0 || recordsUpdated > 0) {
                try {
                    // Switch context to the tenant
                    TenantContext.setTenantId(tenantId);
                    licenseService.recordUsage(today, 0, apiCalls, recordsCreated, recordsUpdated);
                    log.debug("Recorded usage for tenant {}: apiCalls={}, recordsCreated={}, recordsUpdated={}",
                            tenantId, apiCalls, recordsCreated, recordsUpdated);
                } catch (Exception e) {
                    log.error("Failed to record usage for tenant {}: {}", tenantId, e.getMessage());
                } finally {
                    TenantContext.clear();
                }
            }
        });

        // Clean up zero counters
        recordsCreatedCounters.entrySet().removeIf(e -> e.getValue().get() == 0);
        recordsUpdatedCounters.entrySet().removeIf(e -> e.getValue().get() == 0);

        log.info("Usage metrics flushed successfully");
    }

    /**
     * Get current API call count for a tenant (for monitoring/debugging)
     */
    public long getCurrentApiCallCount(Long tenantId) {
        AtomicLong counter = apiCallCounters.get(tenantId);
        return counter != null ? counter.get() : 0;
    }

    /**
     * Get current record creation count for a tenant (for monitoring/debugging)
     */
    public int getCurrentRecordsCreatedCount(Long tenantId) {
        AtomicInteger counter = recordsCreatedCounters.get(tenantId);
        return counter != null ? counter.get() : 0;
    }
}
