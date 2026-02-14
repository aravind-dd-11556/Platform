package com.platform.service.audit;

import com.platform.common.context.TenantContext;
import com.platform.model.dto.audit.AuditLogResponse;
import com.platform.model.entity.AuditLog;
import com.platform.repository.audit.AuditLogRepository;
import jakarta.persistence.criteria.Predicate;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.Instant;
import java.util.*;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
@Slf4j
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public Page<AuditLogResponse> findAuditLogs(String action, String category, Long userId,
                                                  String resourceType, Instant startDate,
                                                  Instant endDate, Pageable pageable) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Specification<AuditLog> spec = buildSpec(tenantId, action, category, userId,
                resourceType, startDate, endDate);
        return auditLogRepository.findAll(spec, pageable).map(this::toResponse);
    }

    public Optional<AuditLogResponse> findById(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return auditLogRepository.findById(id)
                .filter(a -> a.getTenantId().equals(tenantId))
                .map(this::toResponse);
    }

    public Map<String, Object> getSummary(int days) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Instant since = Instant.now().minusSeconds((long) days * 86400);

        Map<String, Object> summary = new LinkedHashMap<>();

        List<Object[]> actionCounts = auditLogRepository.countByActionSince(tenantId, since);
        Map<String, Long> byAction = new LinkedHashMap<>();
        for (Object[] row : actionCounts) {
            byAction.put((String) row[0], (Long) row[1]);
        }
        summary.put("byAction", byAction);

        List<Object[]> categoryCounts = auditLogRepository.countByCategorySince(tenantId, since);
        Map<String, Long> byCategory = new LinkedHashMap<>();
        for (Object[] row : categoryCounts) {
            byCategory.put((String) row[0], (Long) row[1]);
        }
        summary.put("byCategory", byCategory);

        List<Object[]> userCounts = auditLogRepository.countByUserSince(tenantId, since);
        List<Map<String, Object>> topUsers = new ArrayList<>();
        int limit = Math.min(userCounts.size(), 10);
        for (int i = 0; i < limit; i++) {
            Object[] row = userCounts.get(i);
            topUsers.add(Map.of("userId", row[0] != null ? row[0] : "system",
                    "username", row[1] != null ? row[1] : "unknown",
                    "count", row[2]));
        }
        summary.put("topUsers", topUsers);
        summary.put("days", days);

        return summary;
    }

    public void exportCsv(Instant startDate, Instant endDate, HttpServletResponse response) throws IOException {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Specification<AuditLog> spec = buildSpec(tenantId, null, null, null, null, startDate, endDate);
        List<AuditLog> logs = auditLogRepository.findAll(spec);

        response.setContentType("text/csv");
        response.setHeader("Content-Disposition", "attachment; filename=audit_log.csv");

        try (CSVPrinter printer = new CSVPrinter(response.getWriter(),
                CSVFormat.DEFAULT.builder()
                        .setHeader("id", "timestamp", "username", "action", "category",
                                "resourceType", "resourceId", "description", "status",
                                "ipAddress", "correlationId")
                        .build())) {
            for (AuditLog entry : logs) {
                printer.printRecord(
                        entry.getId(),
                        entry.getCreatedAt() != null ? entry.getCreatedAt().toString() : "",
                        entry.getUsername(),
                        entry.getAction(),
                        entry.getCategory(),
                        entry.getResourceType(),
                        entry.getResourceId(),
                        entry.getDescription(),
                        entry.getStatus(),
                        entry.getIpAddress(),
                        entry.getCorrelationId()
                );
            }
        }
    }

    private Specification<AuditLog> buildSpec(Long tenantId, String action, String category,
                                               Long userId, String resourceType,
                                               Instant startDate, Instant endDate) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("tenantId"), tenantId));

            if (action != null && !action.isEmpty()) {
                predicates.add(cb.equal(root.get("action"), action));
            }
            if (category != null && !category.isEmpty()) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (userId != null) {
                predicates.add(cb.equal(root.get("userId"), userId));
            }
            if (resourceType != null && !resourceType.isEmpty()) {
                predicates.add(cb.equal(root.get("resourceType"), resourceType));
            }
            if (startDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), startDate));
            }
            if (endDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), endDate));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private AuditLogResponse toResponse(AuditLog entity) {
        return AuditLogResponse.builder()
                .id(entity.getId())
                .tenantId(entity.getTenantId())
                .userId(entity.getUserId())
                .username(entity.getUsername())
                .action(entity.getAction())
                .category(entity.getCategory())
                .resourceType(entity.getResourceType())
                .resourceId(entity.getResourceId())
                .description(entity.getDescription())
                .details(entity.getDetails())
                .ipAddress(entity.getIpAddress())
                .correlationId(entity.getCorrelationId())
                .status(entity.getStatus())
                .createdAt(entity.getCreatedAt() != null ? entity.getCreatedAt().toString() : null)
                .build();
    }
}
