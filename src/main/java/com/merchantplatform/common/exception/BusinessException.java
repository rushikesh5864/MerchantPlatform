package com.merchantplatform.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Base class for expected, client-facing failures. The message is returned to the client as-is,
 * so it must never contain internal details, credentials or another user's data.
 */
public abstract class BusinessException extends RuntimeException {

    private final HttpStatus status;

    protected BusinessException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
