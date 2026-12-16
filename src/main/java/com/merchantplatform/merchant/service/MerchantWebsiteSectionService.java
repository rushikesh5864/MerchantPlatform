package com.merchantplatform.merchant.service;

import com.merchantplatform.merchant.dto.*;
import com.merchantplatform.merchant.entity.*;
import com.merchantplatform.merchant.repository.MerchantWebsiteSectionRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import jakarta.persistence.criteria.Predicate;

import java.io.IOException;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;

@Service
@RequiredArgsConstructor
@Slf4j
public class MerchantWebsiteSectionService {

    private static final int MAX_SECTIONS_PER_MERCHANT = 20;
    private static final int MAX_IMAGES_PER_SECTION = 10;
    private static final int MAX_PAGE_SIZE = 100;

    private final MerchantWebsiteSectionRepository repository;
    private final WebsiteImageStorageService imageStorageService;

    @Value("${app.base-url}")
    private String baseUrl;

    @Value("${app.upload.website-public-url}")
    private String websitePublicUrl;

    @Value("${app.upload.website-directory}")
    private String websiteDirectory;

    /**
     * Create website section with multiple images.
     */
    @Transactional
    public MerchantWebsiteSectionResponse create(
            Long merchantId,
            MerchantWebsiteSectionRequest request) throws IOException {

        validateMerchantId(merchantId);

        if (request == null) {
            throw new IllegalArgumentException("Section request is required");
        }

        // Check maximum active sections for this merchant.
        if (repository.countByMerchantIdAndStatusNot(
                merchantId, "INACTIVE") >= MAX_SECTIONS_PER_MERCHANT) {

            throw new IllegalArgumentException(
                    "Maximum 20 active website sections are allowed");
        }

        Instant now = Instant.now();

        MerchantWebsiteSection section = MerchantWebsiteSection.builder()
                .merchantId(merchantId)
                .sectionHeader(request.getSectionHeader().trim())
                .sectionType(request.getSectionType())
                .sectionDescription(request.getSectionDescription())
                .alignment(request.getAlignment())
                .displayOrder(request.getDisplayOrder() == null
                        ? 1 : request.getDisplayOrder())
                .status("ACTIVE")
                .images(new ArrayList<>())
                .createdAt(now)
                .updatedAt(now)
                .build();

        // Save first to generate section ID.
        section = repository.saveAndFlush(section);

        List<WebsiteImage> uploadedImages = Collections.emptyList();

        try {

            if (request.getImages() != null
                    && !request.getImages().isEmpty()) {

                uploadedImages = imageStorageService.storeImages(
                        merchantId,
                        section.getId(),
                        request.getImages());

                section.setImages(uploadedImages);
            }

            // Save image metadata in JSONB.
            section = repository.saveAndFlush(section);

            return toResponse(section);

        } catch (Exception exception) {

            try {
                imageStorageService.deleteImages(
                        merchantId,
                        section.getId(),
                        uploadedImages);
            } catch (Exception cleanupException) {
                exception.addSuppressed(cleanupException);
            }

            repository.delete(section);
            repository.flush();

            throw exception;
        }
    }

    /**
     * Get all website sections for a merchant with pagination and filters.
     */
    @Transactional(readOnly = true)
    public Page<MerchantWebsiteSectionResponse> getAll(
            Long merchantId,
            String status,
            String sectionType,
            int page,
            int size,
            String sortBy,
            String sortDirection) {

        validateMerchantId(merchantId);

        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative");
        }

        if (size < 1) {
            throw new IllegalArgumentException(
                    "Page size must be greater than zero");
        }

        Set<String> allowedSortFields = Set.of(
                "displayOrder",
                "createdAt",
                "updatedAt",
                "sectionHeader"
        );

        if (sortBy == null || sortBy.isBlank()) {
            sortBy = "createdAt";
        }

        if (!allowedSortFields.contains(sortBy)) {
            throw new IllegalArgumentException("Invalid sort field");
        }

        Sort.Direction direction =
                "DESC".equalsIgnoreCase(sortDirection)
                        ? Sort.Direction.DESC
                        : Sort.Direction.ASC;

        Pageable pageable = PageRequest.of(
                page,
                Math.min(size, MAX_PAGE_SIZE),
                Sort.by(direction, sortBy)
        );

        Specification<MerchantWebsiteSection> specification =
                (root, query, cb) -> {

                    List<Predicate> predicates = new ArrayList<>();

                    predicates.add(cb.equal(
                            root.get("merchantId"), merchantId));

                    // Exclude inactive sections by default.
                    if (status == null || status.isBlank()) {

                        predicates.add(cb.notEqual(
                                root.get("status"), "INACTIVE"));

                    } else {

                        predicates.add(cb.equal(
                                root.get("status"), status));
                    }

                    if (sectionType != null
                            && !sectionType.isBlank()) {

                        predicates.add(cb.equal(
                                root.get("sectionType"), sectionType));
                    }

                    return cb.and(
                            predicates.toArray(new Predicate[0]));
                };

        return repository.findAll(specification, pageable)
                .map(this::toResponse);
    }

    /**
     * Get section by ID for a merchant.
     */
    @Transactional(readOnly = true)
    public MerchantWebsiteSectionResponse getById(
            Long merchantId,
            Long id) {

        validateMerchantId(merchantId);

        MerchantWebsiteSection section =
                getMerchantSection(id, merchantId);

        return toResponse(section);
    }

    /**
     * Update section details.
     * If new images are supplied, existing images are replaced.
     * If images are not supplied, existing images are retained.
     */
    @Transactional
    public MerchantWebsiteSectionResponse update(
            Long merchantId,
            Long id,
            MerchantWebsiteSectionRequest request) throws IOException {

        validateMerchantId(merchantId);

        if (request == null) {
            throw new IllegalArgumentException("Section request is required");
        }

        MerchantWebsiteSection section =
                getMerchantSection(id, merchantId);

        section.setSectionHeader(request.getSectionHeader().trim());
        section.setSectionType(request.getSectionType());
        section.setSectionDescription(request.getSectionDescription());
        section.setAlignment(request.getAlignment());

        if (request.getDisplayOrder() != null) {
            section.setDisplayOrder(request.getDisplayOrder());
        }

        section.setUpdatedAt(Instant.now());

        List<MultipartFile> newFiles = request.getImages();

        // No new images supplied: retain existing images.
        if (newFiles != null && !newFiles.isEmpty()) {

            List<WebsiteImage> oldImages =
                    new ArrayList<>(section.getImages());

            List<WebsiteImage> newImages =
                    imageStorageService.storeImages(
                            merchantId,
                            id,
                            newFiles);

            section.setImages(newImages);

            try {

                section = repository.saveAndFlush(section);

            } catch (Exception exception) {

                try {
                    imageStorageService.deleteImages(
                            merchantId,
                            id,
                            newImages);
                } catch (Exception cleanupException) {
                    exception.addSuppressed(cleanupException);
                }

                throw exception;
            }

            // Remove old files after saving new image metadata.
            imageStorageService.deleteImages(
                    merchantId,
                    id,
                    oldImages);

        } else {

            section = repository.saveAndFlush(section);
        }

        return toResponse(section);
    }

    /**
     * Change section status.
     */
    @Transactional
    public MerchantWebsiteSectionResponse changeStatus(
            Long merchantId,
            Long id,
            WebsiteSectionStatusRequest request) {

        validateMerchantId(merchantId);

        if (request == null || request.getStatus() == null
                || request.getStatus().isBlank()) {

            throw new IllegalArgumentException(
                    "Section status is required");
        }

        MerchantWebsiteSection section =
                getMerchantSection(id, merchantId);

        section.setStatus(request.getStatus());
        section.setUpdatedAt(Instant.now());

        return toResponse(repository.save(section));
    }

    /**
     * Soft delete section by setting status to INACTIVE.
     */
    @Transactional
    public void delete(Long merchantId, Long id) {

        validateMerchantId(merchantId);

        MerchantWebsiteSection section =
                getMerchantSection(id, merchantId);

        section.setStatus("INACTIVE");
        section.setUpdatedAt(Instant.now());

        repository.save(section);
    }

    /**
     * Add more images to an existing section.
     */
    @Transactional
    public MerchantWebsiteSectionResponse addImages(
            Long merchantId,
            Long id,
            List<MultipartFile> files) throws IOException {

        validateMerchantId(merchantId);

        MerchantWebsiteSection section =
                getMerchantSection(id, merchantId);

        if (files == null || files.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one image is required");
        }

        List<WebsiteImage> existingImages =
                new ArrayList<>(section.getImages());

        long validNewFileCount = files.stream()
                .filter(file -> file != null && !file.isEmpty())
                .count();

        if (existingImages.size() + validNewFileCount
                > MAX_IMAGES_PER_SECTION) {

            throw new IllegalArgumentException(
                    "Maximum 10 images are allowed per section");
        }

        List<WebsiteImage> addedImages =
                imageStorageService.storeImages(
                        merchantId,
                        id,
                        files);

        List<WebsiteImage> combinedImages =
                new ArrayList<>(existingImages);

        int nextOrder = combinedImages.size() + 1;

        for (WebsiteImage image : addedImages) {
            image.setDisplayOrder(nextOrder++);
            combinedImages.add(image);
        }

        section.setImages(combinedImages);
        section.setUpdatedAt(Instant.now());

        try {

            return toResponse(repository.saveAndFlush(section));

        } catch (Exception exception) {

            try {
                imageStorageService.deleteImages(
                        merchantId,
                        id,
                        addedImages);
            } catch (Exception cleanupException) {
                exception.addSuppressed(cleanupException);
            }

            throw exception;
        }
    }

    /**
     * Remove selected images from a section.
     */
    @Transactional
    public MerchantWebsiteSectionResponse removeImages(
            Long merchantId,
            Long id,
            RemoveWebsiteImagesRequest request) {

        validateMerchantId(merchantId);

        if (request == null
                || request.getImageNames() == null
                || request.getImageNames().isEmpty()) {

            throw new IllegalArgumentException(
                    "Image names are required");
        }

        MerchantWebsiteSection section =
                getMerchantSection(id, merchantId);

        Set<String> namesToRemove =
                new HashSet<>(request.getImageNames());

        List<WebsiteImage> existingImages =
                new ArrayList<>(section.getImages());

        Set<String> existingNames = existingImages.stream()
                .map(WebsiteImage::getImageName)
                .collect(Collectors.toSet());

        if (!existingNames.containsAll(namesToRemove)) {
            throw new IllegalArgumentException(
                    "One or more images do not belong to this section");
        }

        List<WebsiteImage> removedImages = existingImages.stream()
                .filter(image ->
                        namesToRemove.contains(image.getImageName()))
                .toList();

        List<WebsiteImage> remainingImages = existingImages.stream()
                .filter(image ->
                        !namesToRemove.contains(image.getImageName()))
                .collect(Collectors.toCollection(ArrayList::new));

        // Reassign display order.
        for (int i = 0; i < remainingImages.size(); i++) {
            remainingImages.get(i).setDisplayOrder(i + 1);
        }

        section.setImages(remainingImages);
        section.setUpdatedAt(Instant.now());

        section = repository.saveAndFlush(section);

        imageStorageService.deleteImages(
                merchantId,
                id,
                removedImages);

        return toResponse(section);
    }

    /**
     * Find section belonging to the supplied merchant.
     */
    private MerchantWebsiteSection getMerchantSection(
            Long id,
            Long merchantId) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Valid section ID is required");
        }

        return repository.findByIdAndMerchantId(id, merchantId)
                .orElseThrow(() -> new NoSuchElementException(
                        "Website section not found"));
    }

    /**
     * Validate merchant ID.
     */
    private void validateMerchantId(Long merchantId) {

        if (merchantId == null || merchantId <= 0) {
            throw new IllegalArgumentException(
                    "Valid merchantId is required");
        }
    }

    /**
     * Convert entity to response DTO.
     */
//    private MerchantWebsiteSectionResponse toResponse(
//            MerchantWebsiteSection section) {
//
//        return MerchantWebsiteSectionResponse.builder()
//                .id(section.getId())
//                .merchantId(section.getMerchantId())
//                .sectionHeader(section.getSectionHeader())
//                .sectionType(section.getSectionType())
//                .sectionDescription(section.getSectionDescription())
//                .alignment(section.getAlignment())
//                .displayOrder(section.getDisplayOrder())
//                .status(section.getStatus())
//                .images(section.getImages())
//                .createdBy(section.getCreatedBy())
//                .createdAt(section.getCreatedAt())
//                .updatedBy(section.getUpdatedBy())
//                .updatedAt(section.getUpdatedAt())
//                .build();
//    }

    /**
     * Convert entity to response DTO.
     *
     * IMPORTANT:
     * Database image paths remain unchanged.
     * Only response DTO receives absolute image URLs.
     */
//    private MerchantWebsiteSectionResponse toResponse(
//            MerchantWebsiteSection section) {
//
//        // CHANGED: Convert each image into a response image
//        // containing its absolute URL.
//        List<WebsiteImage> imageResponses =
//                section.getImages() == null
//                        ? Collections.emptyList()
//                        : section.getImages().stream()
//                        .map(image -> WebsiteImage.builder()
//                                .imageName(image.getImageName())
//                                .imageUrl(buildImageUrl(
//                                        image.getImageUrl()))
//                                .contentType(image.getContentType())
//                                .displayOrder(image.getDisplayOrder())
//                                .build())
//                        .toList();
//
//        return MerchantWebsiteSectionResponse.builder()
//                .id(section.getId())
//                .merchantId(section.getMerchantId())
//                .sectionHeader(section.getSectionHeader())
//                .sectionType(section.getSectionType())
//                .sectionDescription(section.getSectionDescription())
//                .alignment(section.getAlignment())
//                .displayOrder(section.getDisplayOrder())
//                .status(section.getStatus())
//                .images(imageResponses)
//                .createdBy(section.getCreatedBy())
//                .createdAt(section.getCreatedAt())
//                .updatedBy(section.getUpdatedBy())
//                .updatedAt(section.getUpdatedAt())
//                .build();
//    }

    private MerchantWebsiteSectionResponse toResponse(
            MerchantWebsiteSection section) {

        List<WebsiteImageResponse> imageResponses =
                section.getImages() == null
                        ? Collections.emptyList()
                        : section.getImages().stream()
                        .map(this::toImageResponse)
                        .collect(Collectors.toList());

        return MerchantWebsiteSectionResponse.builder()
                .id(section.getId())
                .merchantId(section.getMerchantId())
                .sectionHeader(section.getSectionHeader())
                .sectionType(section.getSectionType())
                .sectionDescription(section.getSectionDescription())
                .alignment(section.getAlignment())
                .displayOrder(section.getDisplayOrder())
                .status(section.getStatus())

                // CHANGED: Return image response DTOs with Base64 data.
                .images(imageResponses)

                .createdBy(section.getCreatedBy())
                .createdAt(section.getCreatedAt())
                .updatedBy(section.getUpdatedBy())
                .updatedAt(section.getUpdatedAt())
                .build();
    }

    /**
     * NEW METHOD:
     * Build complete image URL using application.yml configuration.
     */
    private String buildImageUrl(String imagePath) {

        if (imagePath == null || imagePath.isBlank()) {
            return null;
        }

        try {
            String normalizedPath = imagePath.replace("\\", "/");

            String marker = "/uploads/merchant-websites/";
            int markerIndex = normalizedPath.lastIndexOf(marker);

            if (markerIndex >= 0) {
                normalizedPath = normalizedPath.substring(
                        markerIndex + marker.length());
            } else {
                Path root = Path.of(websiteDirectory)
                        .toAbsolutePath()
                        .normalize();

                Path image = Path.of(normalizedPath);

                if (image.isAbsolute()) {
                    normalizedPath = root.relativize(
                                    image.toAbsolutePath().normalize())
                            .toString()
                            .replace("\\", "/");
                }
            }

            return baseUrl.replaceAll("/+$", "")
                    + websitePublicUrl.replaceAll("/+$", "")
                    + "/"
                    + normalizedPath.replaceAll("^/+", "");

        } catch (Exception ex) {
            log.error("Unable to build website image URL: {}",
                    imagePath, ex);
            return null;
        }
    }

    private WebsiteImageResponse toImageResponse(WebsiteImage image) {

        String imagePath = image.getImageUrl();
        String imageBase64 = null;

        try {
            Path imageFile = resolveImagePath(imagePath);

            byte[] imageBytes = Files.readAllBytes(imageFile);

            imageBase64 = Base64.getEncoder()
                    .encodeToString(imageBytes);

        } catch (Exception ex) {
            log.error("Unable to process website image. Path: {}",
                    imagePath, ex);
        }

        return WebsiteImageResponse.builder()
                .imageName(image.getImageName())
                .imageUrl(buildImageUrl(imagePath))
                .imageBase64(imageBase64)
                .contentType(image.getContentType())
                .displayOrder(image.getDisplayOrder())
                .build();
    }

    private Path resolveImagePath(String imagePath) throws IOException {

        if (imagePath == null || imagePath.isBlank()) {
            throw new IllegalArgumentException("Image path is required");
        }

        Path root = Path.of(websiteDirectory)
                .toAbsolutePath()
                .normalize()
                .toRealPath();

        String normalizedPath = imagePath.replace("\\", "/");

        // Extract the relative path after the last upload directory.
        String marker = "/uploads/merchant-websites/";
        int markerIndex = normalizedPath.lastIndexOf(marker);

        if (markerIndex >= 0) {
            normalizedPath = normalizedPath.substring(
                    markerIndex + marker.length());
        }

        Path image = Path.of(normalizedPath);

        Path resolved;

        if (image.isAbsolute()) {
            resolved = image.toAbsolutePath().normalize();
        } else {
            resolved = root.resolve(image).normalize();
        }

        // Prevent access outside the configured upload directory.
        if (!resolved.startsWith(root)) {
            throw new IllegalArgumentException(
                    "Invalid image path: " + imagePath);
        }

        Path realImage = resolved.toRealPath();

        if (!realImage.startsWith(root)
                || !Files.isRegularFile(realImage)
                || !Files.isReadable(realImage)) {

            throw new IOException(
                    "Image file not found: " + realImage);
        }

        return realImage;
    }
}
