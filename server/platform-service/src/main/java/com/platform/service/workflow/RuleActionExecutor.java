package com.platform.service.workflow;

import com.platform.model.dto.workflow.RuleAction;
import com.platform.model.entity.DataApproval;
import com.platform.model.entity.NotificationLog;
import com.platform.model.enums.ActionType;
import com.platform.repository.workflow.DataApprovalRepository;
import com.platform.service.data.RecordService;
import com.platform.service.notification.NotificationLoggingService;
import com.platform.service.notification.NotificationService;
import com.platform.service.notification.sms.SmsService;
import com.platform.service.notification.sms.SmsServiceFactory;
import com.platform.service.webhook.WebhookService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class RuleActionExecutor {

    private final RecordService recordService;
    private final NotificationService notificationService;
    private final SmsServiceFactory smsServiceFactory;
    private final NotificationLoggingService notificationLoggingService;
    private final DataApprovalRepository approvalRepository;
    private final WebhookService webhookService;
    private final RestTemplate restTemplate;

    public Map<String, Object> execute(RuleAction action, Long entityId, Long recordId,
                                       Map<String, Object> recordData, Long tenantId, Long userId) {
        ActionType type = ActionType.valueOf(action.getType());
        Map<String, Object> logEntry = new LinkedHashMap<>();
        logEntry.put("actionType", type.name());
        logEntry.put("timestamp", Instant.now().toString());

        try {
            switch (type) {
                case UPDATE_FIELD -> executeUpdateField(action, entityId, recordId);
                case CREATE_RECORD -> executeCreateRecord(action);
                case UPDATE_RECORD -> executeUpdateRecord(action);
                case DELETE_RECORD -> executeDeleteRecord(action);
                case SEND_EMAIL -> executeSendEmail(action, recordData);
                case SEND_SMS -> executeSendSms(action, recordData);
                case ASSIGN_RECORD -> executeAssignRecord(action, entityId, recordId);
                case CHANGE_STATUS -> executeChangeStatus(action, entityId, recordId);
                case APPROVAL_REQUEST -> executeApprovalRequest(action, entityId, recordId, tenantId, userId);
                case CALL_WEBHOOK -> executeCallWebhook(action, entityId, recordId, recordData, tenantId);
                case CREATE_TASK -> {
                    logEntry.put("status", "SKIPPED");
                    logEntry.put("reason", "CREATE_TASK not yet implemented");
                    return logEntry;
                }
            }
            logEntry.put("status", "SUCCESS");
        } catch (Exception e) {
            logEntry.put("status", "FAILED");
            logEntry.put("error", e.getMessage());
            log.warn("Action {} failed for entityId={}, recordId={}: {}",
                    type, entityId, recordId, e.getMessage());
        }

        return logEntry;
    }

    private void executeUpdateField(RuleAction action, Long entityId, Long recordId) {
        Map<String, Object> updateFields = Map.of(action.getField(),
                action.getValue() != null ? action.getValue() : "");
        recordService.update(entityId, recordId, updateFields);
    }

    private void executeCreateRecord(RuleAction action) {
        Long targetEntity = action.getTargetEntityId();
        Map<String, Object> fields = action.getFields();
        if (targetEntity == null || fields == null || fields.isEmpty()) {
            throw new IllegalArgumentException("CREATE_RECORD requires targetEntityId and fields");
        }
        recordService.create(targetEntity, fields);
    }

    private void executeUpdateRecord(RuleAction action) {
        Long targetEntity = action.getTargetEntityId();
        Long targetRecord = action.getTargetRecordId();
        Map<String, Object> fields = action.getFields();
        if (targetEntity == null || targetRecord == null || fields == null) {
            throw new IllegalArgumentException("UPDATE_RECORD requires targetEntityId, targetRecordId, and fields");
        }
        recordService.update(targetEntity, targetRecord, fields);
    }

    private void executeDeleteRecord(RuleAction action) {
        Long targetEntity = action.getTargetEntityId();
        Long targetRecord = action.getTargetRecordId();
        if (targetEntity == null || targetRecord == null) {
            throw new IllegalArgumentException("DELETE_RECORD requires targetEntityId and targetRecordId");
        }
        recordService.delete(targetEntity, targetRecord);
    }

    private void executeSendEmail(RuleAction action, Map<String, Object> recordData) {
        String toAddress = resolveEmailAddress(action.getTo(), recordData);
        String template = action.getTemplate() != null ? action.getTemplate() : "Automation Notification";
        notificationService.sendEmail(toAddress, "Automation: " + template, "Triggered by automation rule");
    }

    private void executeSendSms(RuleAction action, Map<String, Object> recordData) {
        String toNumber = resolveFieldValue(action.getTo(), recordData);
        if (toNumber == null || toNumber.isBlank()) {
            throw new IllegalArgumentException("SEND_SMS requires a 'to' phone number or field reference");
        }
        String message = action.getTemplate() != null ? action.getTemplate() : "Platform notification";

        SmsService smsService = smsServiceFactory.getSmsService();
        NotificationLog logEntry = notificationLoggingService.logSend(
                "SMS", smsService.getProviderType(), toNumber, null, message);

        try {
            smsService.sendSms(toNumber, message);
            notificationLoggingService.markSent(logEntry.getId(), null);
        } catch (Exception e) {
            notificationLoggingService.markFailed(logEntry.getId(), e.getMessage());
            throw e;
        }
    }

    private void executeAssignRecord(RuleAction action, Long entityId, Long recordId) {
        String fieldName = action.getField() != null ? action.getField() : "assignedTo";
        Object assignee = action.getAssignToUserId() != null
                ? action.getAssignToUserId()
                : action.getValue();
        if (assignee == null) {
            throw new IllegalArgumentException("ASSIGN_RECORD requires assignToUserId or value");
        }
        recordService.update(entityId, recordId, Map.of(fieldName, assignee));
    }

    private void executeChangeStatus(RuleAction action, Long entityId, Long recordId) {
        String fieldName = action.getField() != null ? action.getField() : "status";
        String newStatus = action.getNewStatus();
        if (newStatus == null) {
            throw new IllegalArgumentException("CHANGE_STATUS requires newStatus");
        }
        recordService.update(entityId, recordId, Map.of(fieldName, newStatus));
    }

    private void executeApprovalRequest(RuleAction action, Long entityId, Long recordId,
                                        Long tenantId, Long userId) {
        if (action.getApproverUserId() == null) {
            throw new IllegalArgumentException("APPROVAL_REQUEST requires approverUserId");
        }
        DataApproval approval = new DataApproval();
        approval.setTenantId(tenantId);
        approval.setEntityId(entityId);
        approval.setApprovalStatus("PENDING");
        approval.setRecordId(recordId);
        approval.setApproverUserId(action.getApproverUserId());
        approval.setRequestedByUserId(userId);
        approval.setRequestReason(action.getApprovalReason());
        approvalRepository.save(approval);
        log.info("Created approval request for record {} in entity {}, approver={}",
                recordId, entityId, action.getApproverUserId());
    }

    private void executeCallWebhook(RuleAction action, Long entityId, Long recordId,
                                     Map<String, Object> recordData, Long tenantId) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("event", "workflow.action");
        payload.put("entityId", entityId);
        payload.put("recordId", recordId);
        payload.put("data", recordData);
        payload.put("timestamp", Instant.now().toString());

        if (action.getWebhookUrl() != null && !action.getWebhookUrl().isBlank()) {
            // Ad-hoc webhook: POST directly to the specified URL
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            if (action.getWebhookHeaders() != null) {
                action.getWebhookHeaders().forEach(headers::set);
            }
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(payload, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(action.getWebhookUrl(), request, String.class);
            log.info("Ad-hoc webhook delivered to {}, status={}", action.getWebhookUrl(), response.getStatusCode());
        } else {
            // Trigger all registered webhooks for this entity
            webhookService.triggerWebhooks("workflow.action", entityId, payload);
            log.info("Triggered registered webhooks for entity={}", entityId);
        }
    }

    private String resolveEmailAddress(String toField, Map<String, Object> recordData) {
        if (toField != null && toField.contains("@")) return toField;
        if (toField != null && recordData.containsKey(toField)) {
            Object value = recordData.get(toField);
            if (value != null) return value.toString();
        }
        return "noreply@platform.local";
    }

    private String resolveFieldValue(String fieldOrValue, Map<String, Object> recordData) {
        if (fieldOrValue == null) return null;
        if (recordData != null && recordData.containsKey(fieldOrValue)) {
            Object value = recordData.get(fieldOrValue);
            return value != null ? value.toString() : null;
        }
        return fieldOrValue;
    }
}
