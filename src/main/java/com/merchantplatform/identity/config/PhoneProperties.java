package com.merchantplatform.identity.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * {@code app.phone.*} settings.
 *
 * @param defaultCountryCode prefix such as {@code +91}, applied to 10-digit numbers entered without one
 */
@ConfigurationProperties(prefix = "app.phone")
public record PhoneProperties(String defaultCountryCode) {
}
