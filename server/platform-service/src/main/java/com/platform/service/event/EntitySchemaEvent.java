package com.platform.service.event;

import com.platform.model.enums.EventType;
import lombok.Getter;

import java.util.Map;

@Getter
public class EntitySchemaEvent extends DomainEvent {

    private final Long entityId;
    private final Long fieldId;

    public EntitySchemaEvent(Object emitter, Long tenantId, Long userId,
                             EventType eventType, Long entityId, Long fieldId,
                             Map<String, Object> payload) {
        super(emitter, tenantId, userId, eventType, "MetaService", payload);
        this.entityId = entityId;
        this.fieldId = fieldId;
    }
}
