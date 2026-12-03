package com.merchantplatform.common.exception;

import org.springframework.http.HttpStatus;

/**
 * 409. The wallet balance, checked under a row lock, cannot cover the requested debit.
 */
public class InsufficientBalanceException extends BusinessException {

    public InsufficientBalanceException() {
        super(HttpStatus.CONFLICT, "Insufficient wallet balance");
    }
}
