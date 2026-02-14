package com.platform.service.event;

import com.platform.model.enums.EventType;
import lombok.Getter;

import java.util.Map;

@Getter
public class AuthEvent extends DomainEvent {

    private final Long targetUserId;
    private final Long roleId;

    public AuthEvent(Object emitter, Long tenantId, Long userId,
                     EventType eventType, Long targetUserId, Long roleId,
                     Map<String, Object> payload) {
        super(emitter, tenantId, userId, eventType, "AuthService", payload);
        this.targetUserId = targetUserId;
        this.roleId = roleId;
    }
}
