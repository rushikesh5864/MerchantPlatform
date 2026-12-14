package com.merchantplatform.merchant.service;

import com.merchantplatform.merchant.entity.WebsiteImage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.*;

@Service
@Slf4j
public class WebsiteImageStorageService {

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;
    private static final int MAX_IMAGES = 10;

    @Value("${app.upload.website-directory}")
    private String uploadDirectory;

    @Value("${app.upload.website-public-url:/uploads/merchant-websites}")
    private String publicUrl;

    public List<WebsiteImage> storeImages(
            Long merchantId,
            Long sectionId,
            List<MultipartFile> files) throws IOException {

        if (files == null || files.isEmpty()) {
            return Collections.emptyList();
        }

        if (files.size() > MAX_IMAGES) {
            throw new IllegalArgumentException(
                    "Maximum 10 images are allowed per section");
        }

        Path sectionDirectory = getSectionDirectory(merchantId, sectionId);
        Files.createDirectories(sectionDirectory);

        List<WebsiteImage> storedImages = new ArrayList<>();

        try {
            for (MultipartFile file : files) {

                if (file == null || file.isEmpty()) {
                    continue;
                }

                if (file.getSize() > MAX_FILE_SIZE) {
                    throw new IllegalArgumentException(
                            "Each image must be 5 MB or smaller");
                }

                String extension = detectImageExtension(file);

                String fileName = UUID.randomUUID() + extension;
                Path target = sectionDirectory.resolve(fileName).normalize();

                if (!target.startsWith(sectionDirectory.normalize())) {
                    throw new IllegalArgumentException("Invalid image path");
                }

                try (InputStream inputStream = file.getInputStream()) {
                    Files.copy(inputStream, target);
                }

                String contentType = extension.equals(".png")
                        ? "image/png" : "image/jpeg";

                storedImages.add(WebsiteImage.builder()
                        .imageName(fileName)
                        .imageUrl(publicUrl + "/merchant-" + merchantId
                                + "/section-" + sectionId + "/" + fileName)
                        .contentType(contentType)
                        .displayOrder(storedImages.size() + 1)
                        .build());
            }

            return storedImages;

        } catch (Exception exception) {
            deleteImages(merchantId, sectionId, storedImages);
            throw exception;
        }
    }

    private String detectImageExtension(MultipartFile file)
            throws IOException {

        // Check actual file signature; do not rely only on MIME type.
        byte[] header = new byte[8];

        try (InputStream input = file.getInputStream()) {
            int read = input.read(header);

            // JPEG signature: FF D8 FF
            if (read >= 3
                    && (header[0] & 0xFF) == 0xFF
                    && (header[1] & 0xFF) == 0xD8
                    && (header[2] & 0xFF) == 0xFF) {
                return ".jpg";
            }

            // PNG signature
            byte[] pngSignature = {
                    (byte) 0x89, 0x50, 0x4E, 0x47,
                    0x0D, 0x0A, 0x1A, 0x0A
            };

            if (read == 8 && Arrays.equals(header, pngSignature)) {
                return ".png";
            }
        }

        throw new IllegalArgumentException(
                "Only valid JPG and PNG images are allowed");
    }

    public void deleteImages(
            Long merchantId,
            Long sectionId,
            List<WebsiteImage> images) {

        if (images == null) {
            return;
        }

        Path directory = getSectionDirectory(merchantId, sectionId);

        for (WebsiteImage image : images) {
            try {
                // Only use the generated stored filename.
                Path file = directory.resolve(image.getImageName()).normalize();

                if (file.startsWith(directory.normalize())) {
                    Files.deleteIfExists(file);
                }
            } catch (IOException exception) {
                log.error("Unable to delete website image: {}",
                        image.getImageName(), exception);
            }
        }
    }

    public void deleteSectionDirectory(Long merchantId, Long sectionId) {
        Path directory = getSectionDirectory(merchantId, sectionId);

        try {
            if (Files.exists(directory)) {
                try (var paths = Files.list(directory)) {
                    paths.forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException exception) {
                            log.error("Unable to delete image {}", path, exception);
                        }
                    });
                }

                Files.deleteIfExists(directory);
            }
        } catch (IOException exception) {
            log.error("Unable to delete section directory {}", directory, exception);
        }
    }

    private Path getSectionDirectory(Long merchantId, Long sectionId) {
        return Paths.get(uploadDirectory)
                .resolve("merchant-" + merchantId)
                .resolve("section-" + sectionId)
                .normalize();
    }
}
