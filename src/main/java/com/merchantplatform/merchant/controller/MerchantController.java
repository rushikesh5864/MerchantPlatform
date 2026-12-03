package com.merchantplatform.merchant.controller;

import java.util.List;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.merchantplatform.common.constants.ApiPaths;
import com.merchantplatform.common.response.ApiResponse;
import com.merchantplatform.merchant.dto.BusinessDetailsRequest;
import com.merchantplatform.merchant.dto.CategoryResponse;
import com.merchantplatform.merchant.dto.MerchantResponse;
import com.merchantplatform.merchant.service.MerchantQueryService;
import com.merchantplatform.merchant.service.MerchantRegistrationService;
import com.merchantplatform.security.SecurityUtils;

@Tag(name = "Merchants")
@RestController
@RequestMapping(ApiPaths.API_V1)
public class MerchantController {

    private final MerchantRegistrationService registrationService;
    private final MerchantQueryService queryService;

    public MerchantController(MerchantRegistrationService registrationService, MerchantQueryService queryService) {
        this.registrationService = registrationService;
        this.queryService = queryService;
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
}
