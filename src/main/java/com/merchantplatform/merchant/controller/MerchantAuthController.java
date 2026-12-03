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
import com.merchantplatform.identity.dto.AuthTokenResponse;
import com.merchantplatform.merchant.dto.MerchantRegistrationRequest;
import com.merchantplatform.merchant.dto.MerchantRegistrationResponse;
import com.merchantplatform.merchant.dto.StaffActivationRequest;
import com.merchantplatform.merchant.service.MerchantRegistrationService;
import com.merchantplatform.merchant.service.StaffService;

/**
 * Public merchant-owner registration and staff account activation.
 */
@Tag(name = "Authentication")
@RestController
@RequestMapping(ApiPaths.API_V1 + "/auth")
public class MerchantAuthController {

    private final MerchantRegistrationService registrationService;
    private final StaffService staffService;

    public MerchantAuthController(MerchantRegistrationService registrationService, StaffService staffService) {
        this.registrationService = registrationService;
        this.staffService = staffService;
    }

    @Operation(summary = "Register a merchant owner and business (OTP purpose REGISTER); the merchant starts PENDING")
    @SecurityRequirements
    @PostMapping("/register/merchant")
    public ResponseEntity<ApiResponse<MerchantRegistrationResponse>> registerMerchant(
            @Valid @RequestBody MerchantRegistrationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
                "Merchant registered. It can operate after approval", registrationService.registerNewOwner(request)));
    }

    @Operation(summary = "Activate a staff login added by a merchant (OTP purpose STAFF_ACTIVATION) and set the password")
    @SecurityRequirements
    @PostMapping("/staff/activate")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> activateStaff(@Valid @RequestBody StaffActivationRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Staff account activated", staffService.activateAccount(request)));
    }
}
