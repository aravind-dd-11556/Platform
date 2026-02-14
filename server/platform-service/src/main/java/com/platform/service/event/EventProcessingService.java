package com.platform.service.event;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.common.context.TenantContext;
import com.platform.service.workflow.RuleEngineService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Set;

/**
 * Core event processing logic shared across all messaging providers.
 * Kafka, SQS, PubSub, and EventHubs consumers all delegate to this service.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EventProcessingService {

    private final ObjectMapper objectMapper;
    private final RuleEngineService ruleEngineService;

    private static final Set<String> RULE_TRIGGERABLE_EVENTS = Set.of(
            "RECORD_CREATED", "RECORD_UPDATED", "RECORD_DELETED");

    /**
     * Process a raw event message (JSON string) from any messaging provider.
     *
     * @param messagePayload JSON string containing the event
     * @param category       Event category (RecordEvent, EntityEvent, AuthEvent, SystemEvent)
     * @param providerType   The provider that delivered this message (for logging)
     */
    @SuppressWarnings("unchecked")
    public void processEvent(String messagePayload, String category, String providerType) {
        try {
            Map<String, Object> event = objectMapper.readValue(
                    messagePayload, new TypeReference<>() {});

            String eventType = (String) event.get("eventType");
            log.info("Consumed {} event via {}: type={}, tenant={}, eventId={}",
                    category, providerType, eventType, event.get("tenantId"), event.get("eventId"));

            // Trigger rule evaluation for record events
            if ("RecordEvent".equals(category) && RULE_TRIGGERABLE_EVENTS.contains(eventType)) {
                Long tenantId = toLong(event.get("tenantId"));
                Long userId = toLong(event.get("userId"));
                Long entityId = toLong(event.get("entityId"));
                Long recordId = toLong(event.get("recordId"));
                Map<String, Object> payload = event.get("payload") instanceof Map
                        ? (Map<String, Object>) event.get("payload") : null;

                if (tenantId != null && entityId != null) {
                    evaluateRulesWithContext(tenantId, userId, entityId, recordId, eventType, payload);
                }
            }

        } catch (Exception e) {
            log.error("Failed to process {} event via {}: {}",
                    category, providerType, e.getMessage(), e);
            throw new RuntimeException("Event processing failed: " + e.getMessage(), e);
        }
    }

    /**
     * Determine the event category from the topic name.
     */
    public String categoryFromTopic(String topic) {
        if (topic.contains("record")) return "RecordEvent";
        if (topic.contains("entity")) return "EntityEvent";
        if (topic.contains("auth")) return "AuthEvent";
        if (topic.contains("system")) return "SystemEvent";
        return "UnknownEvent";
    }

    private void evaluateRulesWithContext(Long tenantId, Long userId, Long entityId,
                                         Long recordId, String eventType,
                                         Map<String, Object> payload) {
        try {
            TenantContext.setTenantId(tenantId);
            TenantContext.setUserId(userId);
            TenantContext.setSystemExecution(true);

            ruleEngineService.evaluateRulesForEvent(tenantId, userId, entityId, recordId, eventType, payload);
        } catch (Exception e) {
            log.error("Rule evaluation failed for entityId={}, recordId={}: {}",
                    entityId, recordId, e.getMessage(), e);
        } finally {
            TenantContext.clear();
        }
    }

    private Long toLong(Object value) {
        if (value == null) return null;
        if (value instanceof Number n) return n.longValue();
        try {
            return Long.parseLong(value.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
