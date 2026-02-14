package com.platform.service.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.model.entity.PlatformEvent;
import com.platform.service.infrastructure.messaging.MessagingServiceFactory;
import com.platform.service.infrastructure.messaging.MessagePublisher;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class KafkaEventPublisher {

    private final EventPersistenceService eventPersistenceService;
    private final MessagingServiceFactory messagingServiceFactory;
    private final ObjectMapper objectMapper;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void handleDomainEvent(DomainEvent event) {
        log.debug("Handling domain event: type={}, tenantId={}", event.getEventType(), event.getTenantId());
        PlatformEvent platformEvent = buildPlatformEvent(event);

        try {
            PlatformEvent saved = eventPersistenceService.saveEvent(platformEvent);
            log.debug("Event persisted: id={}, type={}", saved.getId(), saved.getEventType());

            String topic = event.getEventType().topic();
            String key = String.valueOf(event.getTenantId());
            String value = objectMapper.writeValueAsString(buildKafkaMessage(saved));

            // Use MessagingServiceFactory to get the correct publisher for this tenant
            MessagePublisher publisher = messagingServiceFactory.getMessagePublisher(event.getTenantId());
            log.debug("Publishing event via {} provider for tenant {}",
                    publisher.getProviderType(), event.getTenantId());

            publisher.publishAsync(topic, key, value)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to publish event {} via {}: {}",
                                    saved.getId(), publisher.getProviderType(), ex.getMessage());
                            eventPersistenceService.markEventFailed(saved.getId(), ex.getMessage());
                        } else if (!result.isSuccess()) {
                            log.error("Failed to publish event {} via {}: {}",
                                    saved.getId(), publisher.getProviderType(), result.getErrorMessage());
                            eventPersistenceService.markEventFailed(saved.getId(), result.getErrorMessage());
                        } else {
                            log.debug("Event published via {}: id={}, topic={}, messageId={}",
                                    publisher.getProviderType(), saved.getId(), topic, result.getMessageId());
                            eventPersistenceService.markEventPublished(saved.getId());
                        }
                    });

        } catch (Exception e) {
            log.error("Error processing domain event: {}", e.getMessage(), e);
        }
    }

    private PlatformEvent buildPlatformEvent(DomainEvent event) {
        PlatformEvent.PlatformEventBuilder builder = PlatformEvent.builder()
                .tenantId(event.getTenantId())
                .userId(event.getUserId())
                .eventType(event.getEventType().name())
                .eventStatus("PENDING")
                .source(event.getSource())
                .payload(event.getPayload())
                .metadata(Map.of(
                        "version", "1.0",
                        "correlationId", event.getCorrelationId().toString()
                ))
                .correlationId(event.getCorrelationId())
                .kafkaTopic(event.getEventType().topic());

        if (event instanceof RecordEvent re) {
            builder.entityId(re.getEntityId());
            builder.recordId(re.getRecordId());
        } else if (event instanceof EntitySchemaEvent ese) {
            builder.entityId(ese.getEntityId());
        }

        return builder.build();
    }

    static Map<String, Object> buildKafkaMessage(PlatformEvent event) {
        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("eventId", event.getId().toString());
        msg.put("eventType", event.getEventType());
        msg.put("timestamp", event.getCreatedAt().toString());
        msg.put("source", event.getSource());
        msg.put("tenantId", event.getTenantId());
        msg.put("userId", event.getUserId());
        msg.put("entityId", event.getEntityId());
        msg.put("recordId", event.getRecordId());
        msg.put("payload", event.getPayload());
        msg.put("metadata", event.getMetadata());
        return msg;
    }
}
