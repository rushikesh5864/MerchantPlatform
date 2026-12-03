package com.merchantplatform.identity.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * {@code app.bootstrap.admin.*}: optional one-time creation of the first platform administrator.
 */
@ConfigurationProperties(prefix = "app.bootstrap.admin")
public record AdminBootstrapProperties(String mobile, String password, String firstName) {

    public boolean isConfigured() {
        return mobile != null && !mobile.isBlank() && password != null && !password.isBlank();
    }
}
