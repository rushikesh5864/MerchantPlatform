package com.merchantplatform.merchant.controller;

import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.merchantplatform.common.constants.ApiPaths;
import com.merchantplatform.common.response.ApiResponse;
import com.merchantplatform.merchant.dto.GuestCheckoutRequest;
import com.merchantplatform.merchant.dto.GuestCheckoutResponse;
import com.merchantplatform.merchant.service.GuestCheckoutService;

@Validated
@Tag(name = "Merchant wallet")
@RestController
@RequestMapping(ApiPaths.API_V1 + "/merchants/{merchantId}/wallet/guest-checkouts")
public class MerchantGuestCheckoutController {

    private final GuestCheckoutService guestCheckoutService;

    public MerchantGuestCheckoutController(GuestCheckoutService guestCheckoutService) {
        this.guestCheckoutService = guestCheckoutService;
    }

    @Operation(summary = "Record a completed cash or UPI guest or registered-customer payment")
    @PostMapping
    public ResponseEntity<ApiResponse<GuestCheckoutResponse>> checkout(
            @PathVariable @Positive Long merchantId,
            @RequestHeader("Idempotency-Key") UUID idempotencyKey,
            @Valid @RequestBody GuestCheckoutRequest request) {
        GuestCheckoutResponse response = guestCheckoutService.checkout(merchantId, idempotencyKey, request);
        return ResponseEntity.ok(ApiResponse.success(
                response.guestTransaction() ? "Guest payment collected" : "Registered customer payment recorded",
                response));
    }
}
