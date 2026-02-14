package com.platform.service.monitoring;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class PlatformMetricsService {

    private final MeterRegistry meterRegistry;

    private static final Pattern ID_PATTERN = Pattern.compile("/\\d+");

    public void incrementRecordOperation(String operation, String entityName, Long tenantId) {
        meterRegistry.counter("platform.record.operations",
                "operation", operation,
                "entity", entityName != null ? entityName : "unknown",
                "tenant", String.valueOf(tenantId))
                .increment();
    }

    public void incrementAuthAttempt(boolean success, Long tenantId) {
        meterRegistry.counter("platform.auth.attempts",
                "success", String.valueOf(success),
                "tenant", String.valueOf(tenantId))
                .increment();
    }

    public void incrementAuditEvent(String category, String action) {
        meterRegistry.counter("platform.audit.events",
                "category", category,
                "action", action)
                .increment();
    }

    public Timer.Sample startTimer() {
        return Timer.start(meterRegistry);
    }

    public void recordApiDuration(Timer.Sample sample, String method, String path, int status) {
        sample.stop(meterRegistry.timer("platform.api.duration",
                "method", method,
                "path", normalizePath(path),
                "status", String.valueOf(status)));
    }

    /**
     * Normalize path by replacing numeric IDs to prevent high-cardinality metric explosion.
     * e.g., /api/v1/entities/123/records/456 -> /api/v1/entities/{id}/records/{id}
     */
    private String normalizePath(String path) {
        if (path == null) return "unknown";
        return ID_PATTERN.matcher(path).replaceAll("/{id}");
    }
}
