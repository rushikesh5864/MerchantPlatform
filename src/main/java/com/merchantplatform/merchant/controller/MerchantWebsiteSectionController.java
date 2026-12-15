
package com.merchantplatform.merchant.controller;

import com.merchantplatform.merchant.dto.ApiResponse;
import com.merchantplatform.merchant.dto.*;
import com.merchantplatform.merchant.service.MerchantWebsiteSectionService;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/v1/merchant/website-sections")
@RequiredArgsConstructor
@Validated
public class MerchantWebsiteSectionController {

    private final MerchantWebsiteSectionService service;

    /**
     * Create section with multiple images.
     */
    @Operation(summary = "Create section with multiple images")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<MerchantWebsiteSectionResponse>> create(
            @RequestParam Long merchantId,
            @Valid @ModelAttribute MerchantWebsiteSectionRequest request)
            throws IOException {

        MerchantWebsiteSectionResponse response =
                service.create(merchantId, request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Website section created successfully",
                        response));
    }

    /**
     * Get all sections belonging to a merchant.
     */
    @Operation(summary = "Get all website sections for a merchant")
    @GetMapping
    public ResponseEntity<ApiResponse<Page<MerchantWebsiteSectionResponse>>> getAll(

            @RequestParam Long merchantId,

            @RequestParam(required = false) String status,
            @RequestParam(required = false) String sectionType,

            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,

            @RequestParam(defaultValue = "displayOrder") String sortBy,
            @RequestParam(defaultValue = "ASC") String sortDirection) {

        if (page < 0 || size < 1) {
            throw new IllegalArgumentException(
                    "Invalid pagination parameters");
        }

        Page<MerchantWebsiteSectionResponse> response =
                service.getAll(
                        merchantId,
                        status,
                        sectionType,
                        page,
                        size,
                        sortBy,
                        sortDirection);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Website sections fetched successfully",
                        response));
    }

    /**
     * Get section by ID.
     */
    @Operation(summary = "Get website section by ID")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<MerchantWebsiteSectionResponse>> getById(
            @RequestParam Long merchantId,
            @PathVariable Long id) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Website section fetched successfully",
                        service.getById(merchantId, id)));
    }

    /**
     * Update section and optionally replace images.
     */
    @Operation(summary = "Update website section and optionally replace images")
    @PutMapping(
            value = "/{id}",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ApiResponse<MerchantWebsiteSectionResponse>> update(
            @RequestParam Long merchantId,
            @PathVariable Long id,
            @Valid @ModelAttribute MerchantWebsiteSectionRequest request)
            throws IOException {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Website section updated successfully",
                        service.update(merchantId, id, request)));
    }

    /**
     * Change section status.
     */
    @Operation(summary = "Update website section status")
    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<MerchantWebsiteSectionResponse>> changeStatus(
            @RequestParam Long merchantId,
            @PathVariable Long id,
            @Valid @RequestBody WebsiteSectionStatusRequest request) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Website section status updated successfully",
                        service.changeStatus(merchantId, id, request)));
    }

    /**
     * Soft delete section.
     */
    @Operation(summary = "Delete website section")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @RequestParam Long merchantId,
            @PathVariable Long id) {

        service.delete(merchantId, id);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Website section deactivated successfully",
                        null));
    }

    /**
     * Append images without replacing existing images.
     */
    @Operation(summary = "Add images without replacing existing images")
    @PostMapping(
            value = "/{id}/images",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ApiResponse<MerchantWebsiteSectionResponse>> addImages(
            @RequestParam Long merchantId,
            @PathVariable Long id,
            @RequestParam("images") List<MultipartFile> images)
            throws IOException {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Images added successfully",
                        service.addImages(merchantId, id, images)));
    }

    /**
     * Remove selected images.
     */
    @Operation(summary = "Remove selected images")
    @DeleteMapping("/{id}/images")
    public ResponseEntity<ApiResponse<MerchantWebsiteSectionResponse>> removeImages(
            @RequestParam Long merchantId,
            @PathVariable Long id,
            @Valid @RequestBody RemoveWebsiteImagesRequest request) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Selected images removed successfully",
                        service.removeImages(merchantId, id, request)));
    }

}
