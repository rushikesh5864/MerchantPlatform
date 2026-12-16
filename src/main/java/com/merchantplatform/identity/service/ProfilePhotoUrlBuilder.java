package com.merchantplatform.identity.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Base64;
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

    public ProfilePhotoData toImageData(Long userId, String storedPath) {

        if (storedPath == null || storedPath.isBlank()) {
            return new ProfilePhotoData(null, null, null);
        }

        try {
            Path relativePath = Path.of(
                    storedPath.replace("\\", "/")
            );

            if (relativePath.isAbsolute()) {
                throw new IllegalStateException(
                        "Stored profile photo path must be relative");
            }

            Path resolvedPath = profilePhotoStorageRoot
                    .resolve(relativePath)
                    .normalize();

            // Security: prevent path traversal
            if (!resolvedPath.startsWith(profilePhotoStorageRoot)
                    || resolvedPath.equals(profilePhotoStorageRoot)) {
                throw new IllegalStateException(
                        "Stored profile photo path is outside the configured storage directory");
            }

            if (relativePath.getNameCount() < 2) {
                throw new IllegalStateException(
                        "Stored profile photo path is invalid");
            }

            // Security: resolve symlinks and validate actual file location
            Path realRoot = profilePhotoStorageRoot.toRealPath();
            Path realImagePath = resolvedPath.toRealPath();

            if (!realImagePath.startsWith(realRoot)
                    || !Files.isRegularFile(realImagePath)
                    || !Files.isReadable(realImagePath)) {
                throw new IllegalStateException(
                        "Profile photo file not found or not readable");
            }

            // Read image and convert to Base64
            byte[] imageBytes = Files.readAllBytes(realImagePath);

            String imageBase64 = Base64.getEncoder()
                    .encodeToString(imageBytes);

            // Detect content type
            String contentType = Files.probeContentType(realImagePath);

            if (contentType == null) {
                contentType = getContentTypeFromExtension(realImagePath);
            }

            // Existing URL generation logic
            String userType = relativePath.getName(0)
                    .toString()
                    .toUpperCase(Locale.ROOT);

            String photoPath = ApiPaths.API_V1
                    + "/profile-photos/"
                    + userType
                    + "/"
                    + userId;

            String imageUrl;

            try {
                imageUrl = ServletUriComponentsBuilder
                        .fromCurrentContextPath()
                        .path(photoPath)
                        .toUriString();

            } catch (IllegalStateException ex) {
                imageUrl = baseUrl.replaceAll("/+$", "") + photoPath;
            }

            return new ProfilePhotoData(
                    imageUrl,
                    imageBase64,
                    contentType
            );

        } catch (InvalidPathException ex) {
            throw new IllegalStateException(
                    "Stored profile photo path is invalid", ex);

        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Unable to read profile photo", ex);
        }
    }

    private String getContentTypeFromExtension(Path path) {

        String fileName = path.getFileName()
                .toString()
                .toLowerCase(Locale.ROOT);

        if (fileName.endsWith(".jpg") || fileName.endsWith(".jpeg")) {
            return "image/jpeg";
        }

        if (fileName.endsWith(".png")) {
            return "image/png";
        }

        if (fileName.endsWith(".webp")) {
            return "image/webp";
        }

        return "application/octet-stream";
    }

    // NEW: Small DTO for profile photo data
    public record ProfilePhotoData(
            String imageUrl,
            String imageBase64,
            String contentType
    ) {
    }
}
