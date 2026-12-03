package com.merchantplatform.common.exception;

import org.springframework.http.HttpStatus;

/**
 * 400. The request is well-formed but breaks a business rule.
 */
public class BusinessValidationException extends BusinessException {

    public BusinessValidationException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
