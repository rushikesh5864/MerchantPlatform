package com.merchantplatform.identity.controller;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.merchantplatform.common.constants.ApiPaths;
import com.merchantplatform.common.response.ApiResponse;
import com.merchantplatform.identity.dto.CheckoutPinValidationRequest;
import com.merchantplatform.identity.dto.CheckoutPinValidationResponse;
import com.merchantplatform.identity.service.CheckoutPinService;
import com.merchantplatform.security.SecurityUtils;

@Tag(name = "Checkout")
@RestController
@RequestMapping(ApiPaths.API_V1 + "/me/checkout-pin")
public class CheckoutPinController {

    private final CheckoutPinService checkoutPinService;

    public CheckoutPinController(CheckoutPinService checkoutPinService) {
        this.checkoutPinService = checkoutPinService;
    }

    @Operation(summary = "Validate my checkout PIN before payment")
    @PostMapping("/validate")
    public ResponseEntity<ApiResponse<CheckoutPinValidationResponse>> validate(
            @Valid @RequestBody CheckoutPinValidationRequest request) {
        CheckoutPinValidationResponse response =
                checkoutPinService.validate(SecurityUtils.currentUserId(), request);
        return ResponseEntity.ok(ApiResponse.success("Checkout PIN validated", response));
    }
}
