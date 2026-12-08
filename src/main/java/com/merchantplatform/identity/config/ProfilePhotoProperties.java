package com.merchantplatform.identity.config;

import java.nio.file.Path;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

@ConfigurationProperties(prefix = "app.profile-photo")
public record ProfilePhotoProperties(Path storageDirectory, DataSize maxFileSize) {

    public ProfilePhotoProperties {
        if (storageDirectory == null || storageDirectory.toString().isBlank()) {
            throw new IllegalArgumentException("Profile photo storage directory must not be blank");
        }
        if (maxFileSize == null || maxFileSize.toBytes() <= 0) {
            throw new IllegalArgumentException("Profile photo maximum file size must be positive");
        }
    }
}
