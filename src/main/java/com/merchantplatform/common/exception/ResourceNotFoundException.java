package com.merchantplatform.common.exception;

import org.springframework.http.HttpStatus;

/**
 * 404. Also used when a record exists but belongs to another merchant, customer or family,
 * so responses never confirm the existence of data the caller cannot see.
 */
public class ResourceNotFoundException extends BusinessException {

    public ResourceNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }
}
