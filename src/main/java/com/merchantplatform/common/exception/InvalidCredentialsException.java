package com.merchantplatform.common.exception;

import org.springframework.http.HttpStatus;

/**
 * 401. Wrong mobile number or password. The message is identical for both cases so the response
 * does not reveal whether a mobile number is registered.
 */
public class InvalidCredentialsException extends BusinessException {

    public InvalidCredentialsException() {
        super(HttpStatus.UNAUTHORIZED, "Invalid mobile number or password");
    }

    public InvalidCredentialsException(String message) {
        super(HttpStatus.UNAUTHORIZED, message);
    }
}
