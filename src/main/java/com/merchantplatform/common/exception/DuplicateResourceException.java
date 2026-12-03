package com.merchantplatform.common.exception;

import org.springframework.http.HttpStatus;

/**
 * 409. The resource already exists (for example a registered mobile number or an active membership).
 */
public class DuplicateResourceException extends BusinessException {

    public DuplicateResourceException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
