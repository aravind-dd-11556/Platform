package com.platform.service.event;

import com.platform.model.enums.EventType;
import lombok.Getter;

import java.util.Map;

@Getter
public class RecordEvent extends DomainEvent {

    private final Long entityId;
    private final Long recordId;

    public RecordEvent(Object emitter, Long tenantId, Long userId,
                       EventType eventType, Long entityId, Long recordId,
                       Map<String, Object> payload) {
        super(emitter, tenantId, userId, eventType, "RecordService", payload);
        this.entityId = entityId;
        this.recordId = recordId;
    }
}
