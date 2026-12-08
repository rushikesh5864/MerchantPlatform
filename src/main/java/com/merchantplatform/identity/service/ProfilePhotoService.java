package com.merchantplatform.identity.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import java.util.UUID;

import lombok.extern.slf4j.Slf4j;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.merchantplatform.common.exception.BusinessValidationException;
import com.merchantplatform.common.exception.ResourceNotFoundException;
import com.merchantplatform.identity.config.ProfilePhotoProperties;
import com.merchantplatform.identity.enums.UserType;
import com.merchantplatform.security.AuthenticatedUser;
import com.merchantplatform.security.SecurityUtils;

@Slf4j
@Service
public class ProfilePhotoService {

    private static final byte[] PNG_SIGNATURE = {
            (byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a
    };

    private final ProfilePhotoProperties properties;
    private final ProfilePhotoDatabaseService databaseService;
    private final Path storageRoot;

    public ProfilePhotoService(ProfilePhotoProperties properties, ProfilePhotoDatabaseService databaseService) {
        this.properties = properties;
        this.databaseService = databaseService;
        this.storageRoot = properties.storageDirectory().toAbsolutePath().normalize();
    }

    public void update(String userTypeValue, Long userId, MultipartFile file) {
        UserType userType = parseUserType(userTypeValue);
        if (userId == null || userId < 1) {
            throw new BusinessValidationException("User ID must be positive");
        }
        requireSelf(userType, userId);
        if (file == null || file.isEmpty()) {
            throw new BusinessValidationException("A profile photo file is required");
        }
        if (file.getSize() > properties.maxFileSize().toBytes()) {
            throw fileTooLarge();
        }

        databaseService.requireUser(userType, userId);
        StoredPhoto savedPhoto = store(userType, file);
        String oldPath;
        try {
            oldPath = databaseService.updatePath(userType, userId, savedPhoto.relativePath());
        } catch (RuntimeException ex) {
            deleteNewPhoto(savedPhoto.path());
            throw ex;
        }
        deleteStoredPhoto(oldPath);
    }

    public DownloadPhoto get(String userTypeValue, Long userId) {
        UserType userType = parseUserType(userTypeValue);
        if (userId == null || userId < 1) {
            throw new BusinessValidationException("User ID must be positive");
        }
        String storedPath = databaseService.findPath(userType, userId);
        Path photoPath = resolveStoredPath(storedPath);
        try {
            Path realRoot = storageRoot.toRealPath();
            Path realPhoto = photoPath.toRealPath();
            if (!realPhoto.startsWith(realRoot) || !Files.isRegularFile(realPhoto)) {
                throw new ResourceNotFoundException("Profile photo not found");
            }
            MediaType contentType = contentType(realPhoto);
            return new DownloadPhoto(new FileSystemResource(realPhoto), contentType);
        } catch (IOException ex) {
            throw new ResourceNotFoundException("Profile photo not found");
        }
    }

    private StoredPhoto store(UserType userType, MultipartFile file) {
        Path temporaryPath = null;
        try (InputStream input = file.getInputStream()) {
            byte[] header = input.readNBytes(12);
            String extension = extensionFor(header);
            if (extension == null) {
                throw new BusinessValidationException("Profile photo must be a JPEG, PNG, or WebP image");
            }
            long maximumBytes = properties.maxFileSize().toBytes();
            if (header.length > maximumBytes) {
                throw fileTooLarge();
            }

            Path userDirectory = storageRoot.resolve(userType.name().toLowerCase(Locale.ROOT)).normalize();
            if (!userDirectory.startsWith(storageRoot)) {
                throw new IllegalStateException("Profile photo directory is outside the configured storage directory");
            }
            Files.createDirectories(userDirectory);
            String fileId = UUID.randomUUID().toString();
            temporaryPath = userDirectory.resolve(fileId + ".tmp");
            Path destination = userDirectory.resolve(fileId + "." + extension);
            try (OutputStream output = Files.newOutputStream(temporaryPath, StandardOpenOption.CREATE_NEW,
                    StandardOpenOption.WRITE)) {
                output.write(header);
                long totalBytes = header.length;
                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = input.read(buffer)) != -1) {
                    totalBytes += bytesRead;
                    if (totalBytes > maximumBytes) {
                        throw fileTooLarge();
                    }
                    output.write(buffer, 0, bytesRead);
                }
            }
            moveIntoPlace(temporaryPath, destination);
            temporaryPath = null;
            return new StoredPhoto(userType.name().toLowerCase(Locale.ROOT) + "/" + fileId + "." + extension,
                    destination);
        } catch (BusinessValidationException ex) {
            deleteNewPhoto(temporaryPath);
            throw ex;
        } catch (IOException ex) {
            deleteNewPhoto(temporaryPath);
            throw new IllegalStateException("Could not save profile photo", ex);
        }
    }

    private void moveIntoPlace(Path source, Path destination) throws IOException {
        try {
            Files.move(source, destination, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(source, destination);
        }
    }

    private void deleteStoredPhoto(String storedPath) {
        if (storedPath == null || storedPath.isBlank()) {
            return;
        }
        Path path;
        try {
            path = resolveStoredPath(storedPath);
        } catch (ResourceNotFoundException | InvalidPathException ex) {
            log.warn("Skipping deletion of an invalid stored profile photo path");
            return;
        }
        deleteNewPhoto(path);
    }

    private void deleteNewPhoto(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException ex) {
            log.warn("Could not delete profile photo file {}", path, ex);
        }
    }

    private Path resolveStoredPath(String storedPath) {
        try {
            Path relativePath = Path.of(storedPath);
            if (relativePath.isAbsolute()) {
                throw new ResourceNotFoundException("Profile photo not found");
            }
            Path resolved = storageRoot.resolve(relativePath).normalize();
            if (!resolved.startsWith(storageRoot) || resolved.equals(storageRoot)) {
                throw new ResourceNotFoundException("Profile photo not found");
            }
            return resolved;
        } catch (InvalidPathException ex) {
            throw new ResourceNotFoundException("Profile photo not found");
        }
    }

    private static String extensionFor(byte[] header) {
        if (header.length >= 3 && header[0] == (byte) 0xff && header[1] == (byte) 0xd8
                && header[2] == (byte) 0xff) {
            return "jpg";
        }
        if (header.length >= PNG_SIGNATURE.length && startsWith(header, PNG_SIGNATURE)) {
            return "png";
        }
        if (header.length >= 12 && header[0] == 'R' && header[1] == 'I' && header[2] == 'F'
                && header[3] == 'F' && header[8] == 'W' && header[9] == 'E' && header[10] == 'B'
                && header[11] == 'P') {
            return "webp";
        }
        return null;
    }

    private static boolean startsWith(byte[] value, byte[] prefix) {
        for (int i = 0; i < prefix.length; i++) {
            if (value[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }

    private static MediaType contentType(Path path) {
        String fileName = path.getFileName().toString().toLowerCase(Locale.ROOT);
        if (fileName.endsWith(".jpg") || fileName.endsWith(".jpeg")) {
            return MediaType.IMAGE_JPEG;
        }
        if (fileName.endsWith(".png")) {
            return MediaType.IMAGE_PNG;
        }
        if (fileName.endsWith(".webp")) {
            return MediaType.parseMediaType("image/webp");
        }
        throw new ResourceNotFoundException("Profile photo not found");
    }

    private static UserType parseUserType(String value) {
        if (value == null) {
            throw new BusinessValidationException("User type must be CUSTOMER, MERCHANT, or STAFF");
        }
        try {
            UserType userType = UserType.valueOf(value.toUpperCase(Locale.ROOT));
            if (userType == UserType.ADMIN) {
                throw new BusinessValidationException("User type must be CUSTOMER, MERCHANT, or STAFF");
            }
            return userType;
        } catch (IllegalArgumentException ex) {
            throw new BusinessValidationException("User type must be CUSTOMER, MERCHANT, or STAFF");
        }
    }

    private static void requireSelf(UserType userType, Long userId) {
        AuthenticatedUser currentUser = SecurityUtils.currentUser();
        if (userId == null || !userId.equals(currentUser.userId())
                || !userType.name().equals(currentUser.userType())) {
            throw new AccessDeniedException("Users may only update their own profile photo");
        }
    }

    private static BusinessValidationException fileTooLarge() {
        return new BusinessValidationException("Profile photo exceeds the maximum allowed file size");
    }

    public record DownloadPhoto(Resource resource, MediaType contentType) {
    }

    private record StoredPhoto(String relativePath, Path path) {
    }
}
