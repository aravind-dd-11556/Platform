package com.platform.common.exception;

import org.springframework.http.HttpStatus;

public class DuplicateEntityException extends PlatformException {

    public DuplicateEntityException(String entityType, String fieldName, String value) {
        super(
            String.format("%s with %s '%s' already exists", entityType, fieldName, value),
            HttpStatus.CONFLICT,
            "DUPLICATE_ENTITY"
        );
    }
}
