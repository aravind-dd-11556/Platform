package com.platform.common.exception;

import org.springframework.http.HttpStatus;

public class EntityNotFoundException extends PlatformException {

    public EntityNotFoundException(String entityType, Long id) {
        super(
                String.format("%s with id %d not found", entityType, id),
                HttpStatus.NOT_FOUND,
                "ENTITY_NOT_FOUND"
        );
    }

    public EntityNotFoundException(String message) {
        super(message, HttpStatus.NOT_FOUND, "ENTITY_NOT_FOUND");
    }
}
