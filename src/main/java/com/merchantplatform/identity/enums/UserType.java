package com.merchantplatform.identity.enums;

/**
 * Values written to {@code identity_users.type}: the user's primary kind of account.
 * Authorization never relies on it; roles do (a customer can also be a merchant owner).
 */
public enum UserType {
    CUSTOMER,
    MERCHANT,
    STAFF,
    ADMIN
}
