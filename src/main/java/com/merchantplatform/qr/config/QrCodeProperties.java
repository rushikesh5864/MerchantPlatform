package com.merchantplatform.qr.config;

import java.nio.file.Path;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.qr-code")
public record QrCodeProperties(Path storageDirectory) {

    public QrCodeProperties {
        if (storageDirectory == null || storageDirectory.toString().isBlank()) {
            throw new IllegalArgumentException("QR code storage directory must not be blank");
        }
    }
}
