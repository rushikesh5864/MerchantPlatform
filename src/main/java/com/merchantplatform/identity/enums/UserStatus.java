package com.merchantplatform.identity.enums;

/**
 * Values written to {@code identity_users.status}. Only ACTIVE users can log in or use a token.
 * PENDING is used for staff accounts that have not activated their login yet (Phase 3).
 */
public enum UserStatus {
    ACTIVE,
    PENDING,
    INACTIVE,
    SUSPENDED
}
