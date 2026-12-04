package com.merchantplatform.merchant.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * {@code app.merchant.*} settings.
 *
 * @param autoApprove when {@code true}, a newly registered merchant is ACTIVE at once (its merchant wallet is
 *                    opened in the same transaction) and no platform-admin approval is needed. When
 *                    {@code false}, it starts PENDING until an admin approves it.
 */
@ConfigurationProperties(prefix = "app.merchant")
public record MerchantProperties(boolean autoApprove) {
}
