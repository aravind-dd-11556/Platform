package com.platform.service.monitoring;

import com.platform.model.dto.audit.SecurityAlertResponse;
import com.platform.model.entity.SecurityAlert;
import com.platform.model.enums.AlertSeverity;
import com.platform.model.enums.AlertType;
import com.platform.repository.audit.SecurityAlertRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class SecurityAlertService {

    private final SecurityAlertRepository alertRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public SecurityAlert createAlert(Long tenantId, AlertType type, AlertSeverity severity,
                                     String description, Map<String, Object> details,
                                     Long userId, String sourceIp) {
        // Deduplicate: check if same alert type+user exists in OPEN status within last hour
        if (userId != null) {
            Instant oneHourAgo = Instant.now().minus(1, ChronoUnit.HOURS);
            long existing = alertRepository.countByTenantIdAndAlertTypeAndUserIdAndStatusAndCreatedAtAfter(
                    tenantId, type.name(), userId, "OPEN", oneHourAgo);
            if (existing > 0) {
                log.debug("Deduplicating alert: type={}, userId={}", type, userId);
                return null;
            }
        }

        SecurityAlert alert = SecurityAlert.builder()
                .tenantId(tenantId)
                .alertType(type.name())
                .severity(severity.name())
                .description(description)
                .details(details)
                .userId(userId)
                .sourceIp(sourceIp)
                .build();

        alert = alertRepository.save(alert);
        log.warn("Security alert created: type={}, severity={}, tenant={}", type, severity, tenantId);
        return alert;
    }

    @Transactional
    public SecurityAlertResponse acknowledgeAlert(Long alertId, Long tenantId) {
        SecurityAlert alert = findAlert(alertId, tenantId);
        alert.setStatus("ACKNOWLEDGED");
        return toResponse(alertRepository.save(alert));
    }

    @Transactional
    public SecurityAlertResponse resolveAlert(Long alertId, Long tenantId, Long resolvedBy, String note) {
        SecurityAlert alert = findAlert(alertId, tenantId);
        alert.setStatus("RESOLVED");
        alert.setResolvedBy(resolvedBy);
        alert.setResolvedAt(Instant.now());
        alert.setResolutionNote(note);
        return toResponse(alertRepository.save(alert));
    }

    @Transactional
    public SecurityAlertResponse dismissAlert(Long alertId, Long tenantId) {
        SecurityAlert alert = findAlert(alertId, tenantId);
        alert.setStatus("DISMISSED");
        alert.setResolvedAt(Instant.now());
        return toResponse(alertRepository.save(alert));
    }

    @Transactional(readOnly = true)
    public Page<SecurityAlertResponse> findAlerts(Long tenantId, String alertType, String severity,
                                                   String status, Instant from, Instant to,
                                                   Pageable pageable) {
        Specification<SecurityAlert> spec = buildSpec(tenantId, alertType, severity, status, from, to);
        return alertRepository.findAll(spec, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Optional<SecurityAlertResponse> findById(Long id, Long tenantId) {
        return alertRepository.findById(id)
                .filter(a -> a.getTenantId().equals(tenantId))
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getAlertSummary(Long tenantId) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("open", alertRepository.countByTenantIdAndStatusIn(tenantId, List.of("OPEN")));
        summary.put("acknowledged", alertRepository.countByTenantIdAndStatusIn(tenantId, List.of("ACKNOWLEDGED")));
        summary.put("resolved", alertRepository.countByTenantIdAndStatusIn(tenantId, List.of("RESOLVED")));
        summary.put("dismissed", alertRepository.countByTenantIdAndStatusIn(tenantId, List.of("DISMISSED")));
        return summary;
    }

    private SecurityAlert findAlert(Long alertId, Long tenantId) {
        return alertRepository.findById(alertId)
                .filter(a -> a.getTenantId().equals(tenantId))
                .orElseThrow(() -> new IllegalArgumentException("Alert not found: " + alertId));
    }

    private Specification<SecurityAlert> buildSpec(Long tenantId, String alertType, String severity,
                                                    String status, Instant from, Instant to) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("tenantId"), tenantId));
            if (alertType != null) predicates.add(cb.equal(root.get("alertType"), alertType));
            if (severity != null) predicates.add(cb.equal(root.get("severity"), severity));
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            if (from != null) predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            if (to != null) predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private SecurityAlertResponse toResponse(SecurityAlert alert) {
        return SecurityAlertResponse.builder()
                .id(alert.getId())
                .tenantId(alert.getTenantId())
                .alertType(alert.getAlertType())
                .severity(alert.getSeverity())
                .description(alert.getDescription())
                .details(alert.getDetails())
                .sourceIp(alert.getSourceIp())
                .userId(alert.getUserId())
                .status(alert.getStatus())
                .resolvedBy(alert.getResolvedBy())
                .resolvedAt(alert.getResolvedAt() != null ? alert.getResolvedAt().toString() : null)
                .resolutionNote(alert.getResolutionNote())
                .createdAt(alert.getCreatedAt() != null ? alert.getCreatedAt().toString() : null)
                .build();
    }
}
