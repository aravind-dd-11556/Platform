package com.platform.service.event;

import com.platform.model.enums.EventType;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.util.Map;
import java.util.UUID;

@Getter
public abstract class DomainEvent extends ApplicationEvent {

    private final Long tenantId;
    private final Long userId;
    private final EventType eventType;
    private final String source;
    private final Map<String, Object> payload;
    private final UUID correlationId;

    protected DomainEvent(Object emitter, Long tenantId, Long userId,
                          EventType eventType, String source,
                          Map<String, Object> payload) {
        super(emitter);
        this.tenantId = tenantId;
        this.userId = userId;
        this.eventType = eventType;
        this.source = source;
        this.payload = payload != null ? payload : Map.of();
        this.correlationId = UUID.randomUUID();
    }
}
