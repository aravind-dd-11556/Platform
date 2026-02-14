package com.platform.model.enums;

public enum EventType {
    // Entity schema events
    ENTITY_CREATED, ENTITY_UPDATED, ENTITY_DELETED,
    FIELD_CREATED, FIELD_UPDATED, FIELD_DELETED,

    // Record data events
    RECORD_CREATED, RECORD_UPDATED, RECORD_DELETED,

    // Auth / ACL events
    USER_REGISTERED, USER_LOGIN, USER_UPDATED, USER_DELETED,
    ROLE_ASSIGNED, ROLE_REVOKED,

    // System events
    HEALTH_CHECK, CONFIG_UPDATED;

    public String topic() {
        return switch (this) {
            case ENTITY_CREATED, ENTITY_UPDATED, ENTITY_DELETED,
                 FIELD_CREATED, FIELD_UPDATED, FIELD_DELETED -> "platform.entity.events";
            case RECORD_CREATED, RECORD_UPDATED, RECORD_DELETED -> "platform.record.events";
            case USER_REGISTERED, USER_LOGIN, USER_UPDATED, USER_DELETED,
                 ROLE_ASSIGNED, ROLE_REVOKED -> "platform.auth.events";
            case HEALTH_CHECK, CONFIG_UPDATED -> "platform.system.events";
        };
    }
}
