package com.merchantplatform.common.exception;

import org.springframework.http.HttpStatus;

/**
 * 429. A rate limit (OTP requests, failed logins) was reached.
 */
public class TooManyRequestsException extends BusinessException {

    public TooManyRequestsException(String message) {
        super(HttpStatus.TOO_MANY_REQUESTS, message);
    }
}
