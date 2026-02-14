package com.platform.common.exception;

import org.springframework.http.HttpStatus;

public class ValidationException extends PlatformException {

    public ValidationException(String message) {
        super(message, HttpStatus.UNPROCESSABLE_ENTITY, "VALIDATION_ERROR");
    }
}
