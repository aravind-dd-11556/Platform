package com.platform.service.monitoring;

import com.platform.model.enums.AlertSeverity;
import com.platform.model.enums.AlertType;
import com.platform.repository.acl.LoginAttemptRepository;
import com.platform.repository.audit.AuditLogRepository;
import com.platform.repository.audit.AuditRetentionPolicyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "platform.monitoring.enabled", havingValue = "true", matchIfMissing = true)
public class SecurityMonitoringService {

    private final LoginAttemptRepository loginAttemptRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuditRetentionPolicyRepository retentionPolicyRepository;
    private final SecurityAlertService alertService;

    @Value("${platform.monitoring.brute-force-threshold:10}")
    private int bruteForceThreshold;

    @Value("${platform.monitoring.bulk-access-threshold:100}")
    private int bulkAccessThreshold;

    @Value("${platform.monitoring.check-interval-ms:300000}")
    private int checkIntervalMs;

    @Value("${platform.monitoring.mass-delete-threshold:50}")
    private int massDeleteThreshold;

    /**
     * Check for brute force login attempts every 5 minutes.
     */
    @Scheduled(fixedDelayString = "${platform.monitoring.check-interval-ms:300000}")
    @Transactional(readOnly = true)
    public void checkBruteForce() {
        Instant since = Instant.now().minus(checkIntervalMs, ChronoUnit.MILLIS);

        // Get distinct tenants from retention policies (as a proxy for active tenants)
        retentionPolicyRepository.findAll().forEach(policy -> {
            Long tenantId = policy.getTenantId();
            try {
                List<Object[]> failures = loginAttemptRepository
                        .findTopFailedUsernamesSince(tenantId, since, bruteForceThreshold);

                for (Object[] row : failures) {
                    String username = (String) row[0];
                    long failCount = (Long) row[1];

                    alertService.createAlert(tenantId, AlertType.BRUTE_FORCE, AlertSeverity.HIGH,
                            "Brute force detected: " + failCount + " failed logins for user '" + username + "'",
                            Map.of("username", username, "failedAttempts", failCount,
                                    "windowMs", checkIntervalMs),
                            null, null);
                }
            } catch (Exception e) {
                log.error("Brute force check failed for tenant {}", tenantId, e);
            }
        });
    }

    /**
     * Called on-demand from AuditAspect to check for bulk data access.
     */
    public void checkBulkDataAccess(Long tenantId, Long userId) {
        Instant since = Instant.now().minus(checkIntervalMs, ChronoUnit.MILLIS);
        long readCount = auditLogRepository.countByTenantIdAndUserIdAndActionAndCreatedAtAfter(
                tenantId, userId, "RECORD_READ", since);

        if (readCount > bulkAccessThreshold) {
            alertService.createAlert(tenantId, AlertType.BULK_DATA_ACCESS, AlertSeverity.MEDIUM,
                    "User " + userId + " accessed " + readCount + " records in " +
                            (checkIntervalMs / 60000) + " minutes",
                    Map.of("userId", userId, "readCount", readCount),
                    userId, null);
        }
    }

    /**
     * Called on-demand to check for mass delete operations.
     */
    public void checkMassDelete(Long tenantId, Long userId, int deleteCount) {
        if (deleteCount > massDeleteThreshold) {
            alertService.createAlert(tenantId, AlertType.MASS_DELETE, AlertSeverity.HIGH,
                    "User " + userId + " deleted " + deleteCount + " records",
                    Map.of("userId", userId, "deleteCount", deleteCount),
                    userId, null);
        }
    }
}
