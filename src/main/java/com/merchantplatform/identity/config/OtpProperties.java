package com.merchantplatform.identity.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * {@code app.otp.*} settings.
 *
 * @param pepper    Base64 of at least 32 random bytes; HMAC key for stored OTP hashes
 * @param fixedCode development only: when set (4-8 digits), every OTP issued is this code instead of a
 *                  random one. Allowed only with delivery DEV_RESPONSE; startup fails otherwise.
 */
@ConfigurationProperties(prefix = "app.otp")
public record OtpProperties(
        int length,
        Duration ttl,
        int maxAttempts,
        int maxRequestsPerHour,
        String pepper,
        Delivery delivery,
        String fixedCode) {

    public OtpProperties {
        if (fixedCode != null && fixedCode.isBlank()) {
            fixedCode = null;
        }
        if (fixedCode != null) {
            if (!fixedCode.matches("\\d{4,8}")) {
                throw new IllegalStateException("app.otp.fixed-code must be 4-8 digits");
            }
            if (delivery != Delivery.DEV_RESPONSE) {
                throw new IllegalStateException("app.otp.fixed-code is allowed only with app.otp.delivery=DEV_RESPONSE");
            }
        }
    }

    public enum Delivery {
        /** No delivery channel configured: OTP requests are refused with 503. */
        DISABLED,
        /** The code is returned in the API response. Development and automated tests only. */
        DEV_RESPONSE
    }
}
