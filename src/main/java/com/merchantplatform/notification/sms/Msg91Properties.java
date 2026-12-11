package com.merchantplatform.notification.sms;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.sms.msg91")
public record Msg91Properties(
        String authKey,
        String templateId,
        String applicationName,
        String customerLoginUrl,
        String apiUrl) {}
