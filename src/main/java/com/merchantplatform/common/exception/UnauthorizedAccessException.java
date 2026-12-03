package com.merchantplatform.common.exception;

import org.springframework.http.HttpStatus;

/**
 * 403. The caller is authenticated but not allowed to perform this action.
 */
public class UnauthorizedAccessException extends BusinessException {

    public UnauthorizedAccessException(String message) {
        super(HttpStatus.FORBIDDEN, message);
    }
}
