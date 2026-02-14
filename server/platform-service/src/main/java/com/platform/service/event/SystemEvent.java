package com.platform.service.event;

import com.platform.model.enums.EventType;

import java.util.Map;

public class SystemEvent extends DomainEvent {

    public SystemEvent(Object emitter, Long tenantId, Long userId,
                       EventType eventType, Map<String, Object> payload) {
        super(emitter, tenantId, userId, eventType, "SystemService", payload);
    }
}
