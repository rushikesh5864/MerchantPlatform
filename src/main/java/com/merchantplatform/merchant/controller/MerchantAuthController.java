package com.merchantplatform.merchant.controller;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.merchantplatform.common.constants.ApiPaths;
import com.merchantplatform.common.response.ApiResponse;
import com.merchantplatform.merchant.dto.MerchantRegistrationRequest;
import com.merchantplatform.merchant.dto.MerchantRegistrationResponse;
import com.merchantplatform.merchant.service.MerchantRegistrationService;

/**
 * Public merchant-owner registration.
 */
@Tag(name = "Authentication")
@RestController
@RequestMapping(ApiPaths.API_V1 + "/auth")
public class MerchantAuthController {

    private final MerchantRegistrationService registrationService;

    public MerchantAuthController(MerchantRegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @Operation(summary = "Register a merchant owner and business (OTP purpose REGISTER); the merchant starts PENDING")
    @SecurityRequirements
    @PostMapping("/register/merchant")
    public ResponseEntity<ApiResponse<MerchantRegistrationResponse>> registerMerchant(
            @Valid @RequestBody MerchantRegistrationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
                "Merchant registered, Successfully", registrationService.registerNewOwner(request)));
    }

}
