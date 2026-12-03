package com.merchantplatform.common.exception;

import org.springframework.http.HttpStatus;

/**
 * 503. A required channel (for example OTP delivery) is not configured.
 */
public class ServiceUnavailableException extends BusinessException {

    public ServiceUnavailableException(String message) {
        super(HttpStatus.SERVICE_UNAVAILABLE, message);
    }
}
