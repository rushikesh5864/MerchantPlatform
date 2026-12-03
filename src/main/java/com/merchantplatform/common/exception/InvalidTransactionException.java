package com.merchantplatform.common.exception;

import org.springframework.http.HttpStatus;

/**
 * 400. A financial request cannot be processed as submitted (for example an invalid amount,
 * an inactive wallet, or an idempotency key reused with different details).
 */
public class InvalidTransactionException extends BusinessException {

    public InvalidTransactionException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }

    public InvalidTransactionException(HttpStatus status, String message) {
        super(status, message);
    }
}
