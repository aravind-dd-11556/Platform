package com.platform.service.compliance;

import com.platform.common.context.TenantContext;
import com.platform.model.dto.audit.RetentionPolicyResponse;
import com.platform.model.dto.audit.RetentionPolicyUpdateRequest;
import com.platform.model.entity.AuditRetentionPolicy;
import com.platform.repository.acl.LoginAttemptRepository;
import com.platform.repository.audit.AuditLogRepository;
import com.platform.repository.audit.AuditRetentionPolicyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class RetentionPolicyService {

    private final AuditRetentionPolicyRepository retentionPolicyRepository;
    private final AuditLogRepository auditLogRepository;
    private final LoginAttemptRepository loginAttemptRepository;

    @Transactional(readOnly = true)
    public RetentionPolicyResponse getPolicy(Long tenantId) {
        AuditRetentionPolicy policy = retentionPolicyRepository.findByTenantId(tenantId)
                .orElseGet(() -> AuditRetentionPolicy.builder().tenantId(tenantId).build());
        return toResponse(policy);
    }

    @Transactional
    public RetentionPolicyResponse updatePolicy(Long tenantId, RetentionPolicyUpdateRequest request) {
        AuditRetentionPolicy policy = retentionPolicyRepository.findByTenantId(tenantId)
                .orElseGet(() -> {
                    AuditRetentionPolicy p = AuditRetentionPolicy.builder().tenantId(tenantId).build();
                    return retentionPolicyRepository.save(p);
                });

        if (request.getAuditLogDays() != null) policy.setAuditLogDays(request.getAuditLogDays());
        if (request.getEventLogDays() != null) policy.setEventLogDays(request.getEventLogDays());
        if (request.getLoginLogDays() != null) policy.setLoginLogDays(request.getLoginLogDays());
        if (request.getDocLogDays() != null) policy.setDocLogDays(request.getDocLogDays());

        policy = retentionPolicyRepository.save(policy);
        return toResponse(policy);
    }

    /**
     * Scheduled daily job (3 AM) to enforce retention policies across all tenants.
     */
    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public void applyRetentionPolicies() {
        log.info("Starting retention policy enforcement...");
        List<AuditRetentionPolicy> policies = retentionPolicyRepository.findAll();

        for (AuditRetentionPolicy policy : policies) {
            Long tenantId = policy.getTenantId();
            try {
                TenantContext.setTenantId(tenantId);
                TenantContext.setSystemExecution(true);

                Instant now = Instant.now();

                // Clean audit_log
                Instant auditCutoff = now.minus(policy.getAuditLogDays(), ChronoUnit.DAYS);
                int auditDeleted = auditLogRepository.deleteOlderThan(tenantId, auditCutoff);

                // Clean login_attempt
                Instant loginCutoff = now.minus(policy.getLoginLogDays(), ChronoUnit.DAYS);
                int loginDeleted = loginAttemptRepository.deleteByTenantIdAndAttemptedAtBefore(
                        tenantId, loginCutoff);

                if (auditDeleted > 0 || loginDeleted > 0) {
                    log.info("Retention for tenant {}: auditDeleted={}, loginDeleted={}",
                            tenantId, auditDeleted, loginDeleted);
                }
            } catch (Exception e) {
                log.error("Retention enforcement failed for tenant {}", tenantId, e);
            } finally {
                TenantContext.clear();
            }
        }
        log.info("Retention policy enforcement complete");
    }

    private RetentionPolicyResponse toResponse(AuditRetentionPolicy policy) {
        return RetentionPolicyResponse.builder()
                .id(policy.getId())
                .tenantId(policy.getTenantId())
                .auditLogDays(policy.getAuditLogDays())
                .eventLogDays(policy.getEventLogDays())
                .loginLogDays(policy.getLoginLogDays())
                .docLogDays(policy.getDocLogDays())
                .updatedAt(policy.getUpdatedAt() != null ? policy.getUpdatedAt().toString() : null)
                .build();
    }
}
