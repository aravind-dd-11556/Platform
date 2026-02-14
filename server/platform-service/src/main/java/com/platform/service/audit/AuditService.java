package com.platform.service.audit;

import com.platform.common.context.TenantContext;
import com.platform.model.entity.AuditLog;
import com.platform.repository.audit.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    /**
     * Synchronous audit log write in a new transaction.
     * Survives caller transaction rollback (same pattern as EventPersistenceService).
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(AuditEntry entry) {
        try {
            AuditLog auditLog = AuditLog.builder()
                    .tenantId(resolveTenantId(entry))
                    .userId(resolveUserId(entry))
                    .username(entry.getUsername())
                    .action(entry.getAction())
                    .category(entry.getCategory())
                    .resourceType(entry.getResourceType())
                    .resourceId(entry.getResourceId())
                    .description(entry.getDescription())
                    .details(entry.getDetails())
                    .ipAddress(entry.getIpAddress())
                    .userAgent(entry.getUserAgent())
                    .correlationId(MDC.get("correlationId"))
                    .status(entry.getStatus() != null ? entry.getStatus() : "SUCCESS")
                    .build();

            auditLogRepository.save(auditLog);
        } catch (Exception e) {
            // Audit logging must never disrupt business operations
            log.error("Failed to write audit log: action={}, resource={}/{}",
                    entry.getAction(), entry.getResourceType(), entry.getResourceId(), e);
        }
    }

    /**
     * Async variant for non-critical audit logging (e.g., read operations).
     */
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logAsync(AuditEntry entry) {
        log(entry);
    }

    private Long resolveTenantId(AuditEntry entry) {
        if (entry.getTenantId() != null) return entry.getTenantId();
        return TenantContext.getTenantIdOrDefault();
    }

    private Long resolveUserId(AuditEntry entry) {
        if (entry.getUserId() != null) return entry.getUserId();
        return TenantContext.getUserId();
    }
}
