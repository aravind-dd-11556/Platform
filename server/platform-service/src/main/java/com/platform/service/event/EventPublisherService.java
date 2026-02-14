package com.platform.service.event;

import com.platform.model.enums.EventType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class EventPublisherService {

    private final ApplicationEventPublisher applicationEventPublisher;

    public void publishRecordEvent(EventType type, Long tenantId, Long userId,
                                   Long entityId, Long recordId,
                                   Map<String, Object> payload) {
        try {
            RecordEvent event = new RecordEvent(this, tenantId, userId, type,
                    entityId, recordId, payload);
            applicationEventPublisher.publishEvent(event);
            log.debug("Published domain event: type={}, entityId={}, recordId={}",
                    type, entityId, recordId);
        } catch (Exception e) {
            log.warn("Failed to publish record event {}: {}", type, e.getMessage());
        }
    }

    public void publishEntitySchemaEvent(EventType type, Long tenantId, Long userId,
                                         Long entityId, Long fieldId,
                                         Map<String, Object> payload) {
        try {
            EntitySchemaEvent event = new EntitySchemaEvent(this, tenantId, userId,
                    type, entityId, fieldId, payload);
            applicationEventPublisher.publishEvent(event);
            log.debug("Published domain event: type={}, entityId={}", type, entityId);
        } catch (Exception e) {
            log.warn("Failed to publish entity schema event {}: {}", type, e.getMessage());
        }
    }

    public void publishAuthEvent(EventType type, Long tenantId, Long userId,
                                 Long targetUserId, Long roleId,
                                 Map<String, Object> payload) {
        try {
            AuthEvent event = new AuthEvent(this, tenantId, userId, type,
                    targetUserId, roleId, payload);
            applicationEventPublisher.publishEvent(event);
            log.debug("Published domain event: type={}, targetUserId={}", type, targetUserId);
        } catch (Exception e) {
            log.warn("Failed to publish auth event {}: {}", type, e.getMessage());
        }
    }

    public void publishSystemEvent(EventType type, Long tenantId, Long userId,
                                   Map<String, Object> payload) {
        try {
            SystemEvent event = new SystemEvent(this, tenantId, userId, type, payload);
            applicationEventPublisher.publishEvent(event);
            log.debug("Published domain event: type={}", type);
        } catch (Exception e) {
            log.warn("Failed to publish system event {}: {}", type, e.getMessage());
        }
    }
}
