package com.merchantplatform.identity.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.unit.DataSize;

import com.merchantplatform.common.exception.BusinessValidationException;
import com.merchantplatform.identity.config.ProfilePhotoProperties;
import com.merchantplatform.identity.enums.UserType;
import com.merchantplatform.security.AuthenticatedUser;

import org.mockito.Mockito;

class ProfilePhotoServiceTest {

    private static final Long USER_ID = 42L;
    private static final byte[] PNG_CONTENT = {
            (byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 0x01
    };

    @TempDir
    Path temporaryDirectory;

    private ProfilePhotoDatabaseService databaseService;
    private ProfilePhotoService service;

    @BeforeEach
    void setUp() {
        databaseService = Mockito.mock(ProfilePhotoDatabaseService.class);
        service = new ProfilePhotoService(
                new ProfilePhotoProperties(temporaryDirectory, DataSize.ofBytes(1024)),
                databaseService);
        AuthenticatedUser caller = new AuthenticatedUser(USER_ID, UserType.CUSTOMER.name(), Set.of(), List.of());
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(caller, null, List.of()));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void updateStoresNewPhotoAndDeletesOldPhoto() throws Exception {
        Path oldPhoto = temporaryDirectory.resolve("customer/old.png");
        Files.createDirectories(oldPhoto.getParent());
        Files.write(oldPhoto, PNG_CONTENT);
        when(databaseService.updatePath(Mockito.eq(UserType.CUSTOMER), Mockito.eq(USER_ID), Mockito.anyString()))
                .thenReturn("customer/old.png");

        service.update("CUSTOMER", USER_ID, pngUpload());

        assertFalse(Files.exists(oldPhoto));
        Path newPhoto = temporaryDirectory.resolve("customer");
        try (var photos = Files.list(newPhoto)) {
            Path savedPhoto = photos.findFirst().orElseThrow();
            assertTrue(savedPhoto.getFileName().toString().matches("[0-9a-f-]{36}\\.png"));
            assertEquals(PNG_CONTENT.length, Files.size(savedPhoto));
        }
        verify(databaseService).requireUser(UserType.CUSTOMER, USER_ID);
    }

    @Test
    void retrievalUsesStoredPathAndImageContentType() throws Exception {
        Path photo = temporaryDirectory.resolve("merchant/photo.png");
        Files.createDirectories(photo.getParent());
        Files.write(photo, PNG_CONTENT);
        when(databaseService.findPath(UserType.MERCHANT, USER_ID)).thenReturn("merchant/photo.png");

        ProfilePhotoService.DownloadPhoto result = service.get("MERCHANT", USER_ID);

        assertTrue(result.resource() instanceof FileSystemResource);
        assertEquals(MediaType.IMAGE_PNG, result.contentType());
        assertEquals(photo.toRealPath(), result.resource().getFile().toPath());
    }

    @Test
    void rejectsUnsupportedImageContentBeforeUpdatingDatabase() {
        MockMultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png",
                new byte[] {1, 2, 3});

        assertThrows(BusinessValidationException.class, () -> service.update("CUSTOMER", USER_ID, file));

        verify(databaseService).requireUser(UserType.CUSTOMER, USER_ID);
        Mockito.verify(databaseService, Mockito.never()).updatePath(
                Mockito.any(), Mockito.any(), Mockito.any());
    }

    @Test
    void preventsUpdatingAnotherUsersPhoto() {
        assertThrows(AccessDeniedException.class, () -> service.update("MERCHANT", USER_ID, pngUpload()));

        Mockito.verifyNoInteractions(databaseService);
    }

    @Test
    void rejectsPhotosLargerThanConfiguredLimit() {
        MockMultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png", new byte[1025]);

        assertThrows(BusinessValidationException.class, () -> service.update("CUSTOMER", USER_ID, file));

        Mockito.verifyNoInteractions(databaseService);
    }

    private static MockMultipartFile pngUpload() {
        return new MockMultipartFile("file", "avatar.png", "image/png", PNG_CONTENT);
    }
}
