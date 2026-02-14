package com.platform.service.compliance;

import com.platform.repository.acl.AclUserRepository;
import com.platform.repository.audit.AuditLogRepository;
import com.platform.repository.audit.SecurityAlertRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class ComplianceReportService {

    private final AuditLogRepository auditLogRepository;
    private final AclUserRepository userRepository;
    private final SecurityAlertRepository alertRepository;

    /**
     * Audit Summary: action counts, category breakdown, top users for a date range.
     */
    public Map<String, Object> generateAuditSummaryReport(Long tenantId, Instant from, Instant to) {
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("reportType", "AUDIT_SUMMARY");
        report.put("tenantId", tenantId);
        report.put("from", from.toString());
        report.put("to", to.toString());

        // Action counts
        List<Object[]> actionCounts = auditLogRepository.countByActionSince(tenantId, from);
        Map<String, Long> byAction = new LinkedHashMap<>();
        long total = 0;
        for (Object[] row : actionCounts) {
            long count = (Long) row[1];
            byAction.put((String) row[0], count);
            total += count;
        }
        report.put("totalEvents", total);
        report.put("byAction", byAction);

        // Category breakdown
        List<Object[]> categoryCounts = auditLogRepository.countByCategorySince(tenantId, from);
        Map<String, Long> byCategory = new LinkedHashMap<>();
        for (Object[] row : categoryCounts) {
            byCategory.put((String) row[0], (Long) row[1]);
        }
        report.put("byCategory", byCategory);

        // Top users
        List<Object[]> userCounts = auditLogRepository.countByUserSince(tenantId, from);
        List<Map<String, Object>> topUsers = new ArrayList<>();
        for (int i = 0; i < Math.min(userCounts.size(), 10); i++) {
            Object[] row = userCounts.get(i);
            topUsers.add(Map.of(
                    "userId", row[0] != null ? row[0] : "system",
                    "username", row[1] != null ? row[1] : "unknown",
                    "actionCount", row[2]));
        }
        report.put("topUsers", topUsers);
        report.put("generatedAt", Instant.now().toString());

        return report;
    }

    /**
     * Access Report: permission changes, role assignments, access denied events.
     */
    public Map<String, Object> generateAccessReport(Long tenantId, Instant from, Instant to) {
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("reportType", "ACCESS_REPORT");
        report.put("tenantId", tenantId);
        report.put("from", from.toString());
        report.put("to", to.toString());

        // Filter audit log for ACL category
        List<Object[]> aclActions = auditLogRepository.countByActionSince(tenantId, from);
        Map<String, Long> aclChanges = new LinkedHashMap<>();
        for (Object[] row : aclActions) {
            String action = (String) row[0];
            if (action.contains("ACCESS") || action.contains("PERMISSION") ||
                action.contains("ROLE") || action.contains("SHARE") || action.equals("ACCESS_DENIED")) {
                aclChanges.put(action, (Long) row[1]);
            }
        }
        report.put("aclChanges", aclChanges);
        report.put("generatedAt", Instant.now().toString());

        return report;
    }

    /**
     * Security Report: login failures, security alerts, brute force events.
     */
    public Map<String, Object> generateSecurityReport(Long tenantId, Instant from, Instant to) {
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("reportType", "SECURITY_REPORT");
        report.put("tenantId", tenantId);
        report.put("from", from.toString());
        report.put("to", to.toString());

        // Open alerts count
        long openAlerts = alertRepository.countByTenantIdAndStatusIn(tenantId, List.of("OPEN", "ACKNOWLEDGED"));
        report.put("openAlerts", openAlerts);

        // Auth-related audit events
        List<Object[]> authActions = auditLogRepository.countByActionSince(tenantId, from);
        Map<String, Long> authEvents = new LinkedHashMap<>();
        for (Object[] row : authActions) {
            String action = (String) row[0];
            if (action.startsWith("LOGIN") || action.equals("LOGOUT") || action.equals("PASSWORD_CHANGE")
                || action.startsWith("MFA") || action.equals("ACCESS_DENIED")) {
                authEvents.put(action, (Long) row[1]);
            }
        }
        report.put("authEvents", authEvents);
        report.put("generatedAt", Instant.now().toString());

        return report;
    }

    /**
     * Data Inventory: user counts, entity summary.
     */
    public Map<String, Object> generateDataInventoryReport(Long tenantId) {
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("reportType", "DATA_INVENTORY");
        report.put("tenantId", tenantId);

        long userCount = userRepository.countByTenantIdAndStatusNot(tenantId, "DELETED");
        report.put("activeUsers", userCount);
        report.put("generatedAt", Instant.now().toString());

        return report;
    }
}
