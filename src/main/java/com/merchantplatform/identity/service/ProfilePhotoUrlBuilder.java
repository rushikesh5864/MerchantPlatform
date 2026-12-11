package com.merchantplatform.identity.service;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.merchantplatform.common.constants.ApiPaths;
import com.merchantplatform.identity.config.ProfilePhotoProperties;

@Component
public class ProfilePhotoUrlBuilder {

    private final Path profilePhotoStorageRoot;
    private final String baseUrl;

    public ProfilePhotoUrlBuilder(ProfilePhotoProperties properties,
                                  @Value("${app.base-url:http://localhost:8080}") String baseUrl) {
        this.profilePhotoStorageRoot = properties.storageDirectory().toAbsolutePath().normalize();
        this.baseUrl = baseUrl;
    }

    public String toUrl(Long userId, String storedPath) {
        if (storedPath == null || storedPath.isBlank()) {
            return null;
        }
        Path relativePath;
        try {
            relativePath = Path.of(storedPath);
        } catch (InvalidPathException ex) {
            throw new IllegalStateException("Stored profile photo path is invalid", ex);
        }
        if (relativePath.isAbsolute()) {
            throw new IllegalStateException("Stored profile photo path must be relative");
        }
        Path resolvedPath = profilePhotoStorageRoot.resolve(relativePath).normalize();
        if (!resolvedPath.startsWith(profilePhotoStorageRoot) || resolvedPath.equals(profilePhotoStorageRoot)) {
            throw new IllegalStateException("Stored profile photo path is outside the configured storage directory");
        }
        if (relativePath.getNameCount() < 2) {
            throw new IllegalStateException("Stored profile photo path is invalid");
        }

        String userType = relativePath.getName(0).toString().toUpperCase(Locale.ROOT);
        String photoPath = ApiPaths.API_V1 + "/profile-photos/" + userType + "/" + userId;
        try {
            return ServletUriComponentsBuilder.fromCurrentContextPath()
                    .path(photoPath)
                    .toUriString();
        } catch (IllegalStateException ex) {
            return baseUrl.replaceAll("/+$", "") + photoPath;
        }
    }
}
