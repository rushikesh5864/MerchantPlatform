package com.merchantplatform.merchant.controller;

import java.util.List;

import com.merchantplatform.customer.dto.AddFamilyMembersRequest;
import com.merchantplatform.customer.dto.FamilyMemberResponse;
import com.merchantplatform.merchant.dto.*;
import com.merchantplatform.merchant.service.MerchantOfferService;
import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.merchantplatform.common.constants.ApiPaths;
import com.merchantplatform.common.response.ApiResponse;
import com.merchantplatform.merchant.service.MerchantQueryService;
import com.merchantplatform.merchant.service.MerchantRegistrationService;
import com.merchantplatform.security.SecurityUtils;

@Tag(name = "Merchants")
@RestController
@RequestMapping(ApiPaths.API_V1)
public class MerchantController {

    private final MerchantRegistrationService registrationService;
    private final MerchantQueryService queryService;
    private final MerchantOfferService offerService;

    public MerchantController(MerchantRegistrationService registrationService, MerchantQueryService queryService,
                              MerchantOfferService offerService) {
        this.registrationService = registrationService;
        this.queryService = queryService;
        this.offerService = offerService;
    }

    @Operation(summary = "List active merchant categories")
    @SecurityRequirements
    @GetMapping("/merchant-categories")
    public ResponseEntity<ApiResponse<List<CategoryResponse>>> categories() {
        return ResponseEntity.ok(ApiResponse.success(queryService.activeCategories()));
    }

    @Operation(summary = "Register a business for the signed-in user (e.g. an existing customer); starts PENDING")
    @PostMapping("/me/merchants")
    public ResponseEntity<ApiResponse<MerchantResponse>> registerForMe(@Valid @RequestBody BusinessDetailsRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
                "Merchant registered. It can operate after approval",
                registrationService.registerForExistingUser(SecurityUtils.currentUserId(), request)));
    }

    @Operation(summary = "Merchant details (owner, manager or cashier of this merchant)")
    @GetMapping("/merchants/{merchantId}")
    public ResponseEntity<ApiResponse<MerchantResponse>> get(@PathVariable Long merchantId) {
        return ResponseEntity.ok(ApiResponse.success(queryService.getForMember(merchantId)));
    }

    @Operation(summary = "Search merchants by name or phone number")
    @GetMapping("/search")
    public ResponseEntity<ApiResponse<Page<MerchantSearchResponse>>> searchMerchants(
            @RequestParam String search,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success(registrationService.searchMerchants(search, page, size)));
    }

    @Operation(summary = "Fetch all merchants details with pagination")
    @GetMapping("/all-merchants")
    public ResponseEntity<ApiResponse<Page<MerchantDetailsDto>>> getAllMerchantDetails(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                        registrationService.getAllMerchantDetails(page, size)));
    }

    @Operation(summary = "Fetch all merchant details against category-code")
    @GetMapping("/merchants-by-category")
    public ResponseEntity<ApiResponse<Page<MerchantCategoryDetailsDto>>> getMerchantDetailsByCategoryCode(
            @RequestParam String categoryCode, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                registrationService.getMerchantDetailsByCategoryCode(categoryCode, page, size)));
    }

    @Operation(summary = "Create offer for merchant")
    @PostMapping("/create-offer")
    public ResponseEntity<ApiResponse<MerchantOfferResponse>> createOfferAgainstMerchantId(
            @RequestBody MerchantOfferRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.success("Offer created successfully",
                        offerService.createOfferAgainstMerchantId(request)));
    }

    @Operation(summary = "Get offer details against merchant Id")
    @GetMapping("/offer")
    public ResponseEntity<ApiResponse<MerchantOfferResponse>> getOfferAgainstMerchantId(
            @RequestParam int merchantId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.success("Offer fetch successfully",
                        offerService.getOfferAgainstMerchantId(merchantId)));
    }

    @Operation(summary = "Explore merchant for website")
    @GetMapping("/explore-merchant")
    public ResponseEntity<ApiResponse<ExploreMerchantWebsiteResponse>> exploreMerchantWebsiteAgainstMerchantId(
            @RequestParam Long merchantId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.success("Explore merchant website successfully",
                        offerService.exploreMerchantWebsiteAgainstMerchantId(merchantId)));
    }

    @Operation(summary = "Update offer for merchant by merchantId and offerId")
    @PutMapping("/update-offer")
    public ResponseEntity<ApiResponse<MerchantOfferResponse>> updateOffer(
            @RequestParam Long offerId, @RequestBody MerchantOfferRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.success("Offer updated successfully",
                        offerService.updateOffer(offerId, request)));
    }

    @Operation(summary = "Delete offer for merchant offerId")
    @PatchMapping("/delete-offer")
    public ResponseEntity<ApiResponse<MerchantOfferResponse>> inactiveOffer(
            @RequestParam Long offerId, @RequestParam String status) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.success("Offer deleted successfully",
                        offerService.inactiveOffer(offerId, status)));
    }

    @Operation(summary = "Delete merchants by merchantId")
    @PatchMapping("/delete-merchant")
    public ResponseEntity<ApiResponse<MerchantDetailsDto>> deleteMerchant(
            @RequestParam Long merchantId) {
            return ResponseEntity.status(HttpStatus.OK).
                body(ApiResponse.success("Merchant deleted successfully",
                        registrationService.deleteMerchant(merchantId)));
    }

    @Operation(summary = "Update merchant by merchantId")
    @PutMapping("/update-merchant")
    public ResponseEntity<ApiResponse<MerchantResponse>> updateMerchant(@RequestBody MerchantDto request) {
        return ResponseEntity.ok(ApiResponse.success("Merchant updated successfully",
                registrationService.updateMerchant( request)));
    }



}
