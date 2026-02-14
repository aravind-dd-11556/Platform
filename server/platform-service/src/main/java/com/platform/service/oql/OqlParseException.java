package com.platform.service.oql;

import com.platform.common.exception.PlatformException;
import org.springframework.http.HttpStatus;

public class OqlParseException extends PlatformException {
    public OqlParseException(String message) {
        super(message, HttpStatus.BAD_REQUEST, "OQL_PARSE_ERROR");
    }
}
