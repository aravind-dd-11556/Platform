package com.platform.service.workflow;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.model.entity.DataApproval;
import com.platform.repository.workflow.DataApprovalRepository;
import com.platform.service.notification.InAppNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class ApprovalEscalationScheduler {

    private final DataApprovalRepository approvalRepository;
    private final ObjectMapper objectMapper;
    private final InAppNotificationService notificationService;

    /**
     * Check for timed-out approval steps every 5 minutes.
     */
    @Scheduled(fixedRate = 300000)
    @Transactional
    public void checkEscalations() {
        // Find all approvals that are IN_PROGRESS with escalation config
        List<DataApproval> inProgress = approvalRepository
                .findByText07AndStatusNot("IN_PROGRESS", "DELETED");

        for (DataApproval approval : inProgress) {
            if (approval.getEscalationConfigJson() == null || approval.getEscalationConfigJson().isBlank()) {
                continue;
            }

            try {
                Map<String, Object> escalationConfig = deserializeMap(approval.getEscalationConfigJson());
                int timeoutMinutes = ((Number) escalationConfig.getOrDefault("timeoutMinutes", 0)).intValue();
                if (timeoutMinutes <= 0) continue;

                // Check if current step has timed out
                Instant stepStartedAt = approval.getUpdatedAt();
                if (stepStartedAt.plus(timeoutMinutes, ChronoUnit.MINUTES).isBefore(Instant.now())) {
                    escalate(approval, escalationConfig);
                }
            } catch (Exception e) {
                log.error("Escalation check failed for approval {}: {}", approval.getId(), e.getMessage());
            }
        }
    }

    private void escalate(DataApproval approval, Map<String, Object> escalationConfig) {
        Long escalateToUserId = escalationConfig.get("escalateToUserId") != null
                ? ((Number) escalationConfig.get("escalateToUserId")).longValue()
                : null;

        if (escalateToUserId != null) {
            // Reassign to escalation user
            approval.setApproverUserId(escalateToUserId);
            approval.setChainStatus("ESCALATED");
            approvalRepository.save(approval);

            notificationService.send(approval.getTenantId(), escalateToUserId,
                    "Escalated Approval Request",
                    "An approval request has been escalated to you due to timeout.",
                    "WARNING", "APPROVAL", null);

            log.info("Approval {} escalated to user {}", approval.getId(), escalateToUserId);
        } else {
            // No escalation target — just log
            log.warn("Approval {} timed out but no escalation target configured", approval.getId());
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> deserializeMap(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            return Map.of();
        }
    }
}
