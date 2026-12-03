package com.merchantplatform.identity.dto;

import java.time.Instant;

/**
 * Returned by login and registration.
 */
public record AuthTokenResponse(
        String accessToken,
        String tokenType,
        Instant expiresAt,
        UserProfileResponse user) {

    public static AuthTokenResponse bearer(String token, Instant expiresAt, UserProfileResponse user) {
        return new AuthTokenResponse(token, "Bearer", expiresAt, user);
    }

    @Override
    public String toString() {
        return "AuthTokenResponse[redacted]";
    }
}
