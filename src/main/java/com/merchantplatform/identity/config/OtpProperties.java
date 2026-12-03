package com.merchantplatform.identity.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * {@code app.otp.*} settings.
 *
 * @param pepper Base64 of at least 32 random bytes; HMAC key for stored OTP hashes
 */
@ConfigurationProperties(prefix = "app.otp")
public record OtpProperties(
        int length,
        Duration ttl,
        int maxAttempts,
        int maxRequestsPerHour,
        String pepper,
        Delivery delivery) {

    public enum Delivery {
        /** No delivery channel configured: OTP requests are refused with 503. */
        DISABLED,
        /** The code is returned in the API response. Development and automated tests only. */
        DEV_RESPONSE
    }
}
