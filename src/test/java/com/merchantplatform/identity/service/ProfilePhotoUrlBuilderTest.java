package com.merchantplatform.identity.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.util.unit.DataSize;

import com.merchantplatform.identity.config.ProfilePhotoProperties;

class ProfilePhotoUrlBuilderTest {

    @TempDir
    Path storageDirectory;

    @Test
    void buildsCompleteUrlFromConfiguredBaseUrlWhenNoRequestIsAvailable() {
        ProfilePhotoUrlBuilder builder = new ProfilePhotoUrlBuilder(
                new ProfilePhotoProperties(storageDirectory, DataSize.ofMegabytes(5)),
                "https://merchant.example/");

        assertEquals("https://merchant.example/api/v1/profile-photos/STAFF/42",
                builder.toUrl(42L, "staff/avatar.png"));
        assertNull(builder.toUrl(42L, null));
    }

    @Test
    void rejectsPathsOutsideThePhotoStorageDirectory() {
        ProfilePhotoUrlBuilder builder = new ProfilePhotoUrlBuilder(
                new ProfilePhotoProperties(storageDirectory, DataSize.ofMegabytes(5)),
                "https://merchant.example");

        assertThrows(IllegalStateException.class, () -> builder.toUrl(42L, "../avatar.png"));
    }
}
