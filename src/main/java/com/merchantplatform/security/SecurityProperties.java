package com.merchantplatform.security;

import java.time.Duration;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * {@code app.security.*} settings (see application.yml). Values come from environment variables.
 */
@ConfigurationProperties(prefix = "app.security")
public record SecurityProperties(int passwordStrength, Jwt jwt, Cors cors, Login login) {

    /** @param secret Base64 of at least 32 random bytes (HS256 key) */
    public record Jwt(String secret, Duration expiration, String issuer) {
    }

    public record Cors(List<String> allowedOrigins) {
    }

    /** Failed-login protection per mobile number. */
    public record Login(int maxFailures, Duration window) {
    }
}
