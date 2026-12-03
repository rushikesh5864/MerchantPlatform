package com.merchantplatform.common.exception;

import org.springframework.http.HttpStatus;

/**
 * 403. Correct credentials, but the account is not ACTIVE.
 */
public class AccountInactiveException extends BusinessException {

    public AccountInactiveException() {
        super(HttpStatus.FORBIDDEN, "Account is not active");
    }
}
