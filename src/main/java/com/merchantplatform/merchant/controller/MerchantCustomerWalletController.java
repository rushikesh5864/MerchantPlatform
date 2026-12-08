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
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.merchantplatform.common.constants.ApiPaths;
import com.merchantplatform.common.response.ApiResponse;
import com.merchantplatform.merchant.dto.CustomerWalletTopUpRequest;
import com.merchantplatform.merchant.dto.CustomerWalletTopUpResponse;
import com.merchantplatform.merchant.service.MerchantCustomerWalletService;

@Validated
@Tag(name = "Merchant customers")
@RestController
@RequestMapping(ApiPaths.API_V1 + "/merchants/{merchantId}/customers")
public class MerchantCustomerWalletController {

    private final MerchantCustomerWalletService walletService;

    public MerchantCustomerWalletController(MerchantCustomerWalletService walletService) {
        this.walletService = walletService;
    }

    @Operation(summary = "Credit a customer wallet; first credit associates the customer with this merchant")
    @PostMapping("/{customerUserId}/wallet/top-ups")
    public ResponseEntity<ApiResponse<CustomerWalletTopUpResponse>> topUp(
            @PathVariable @Positive Long merchantId,
            @PathVariable @Positive Long customerUserId,
            @RequestHeader("Idempotency-Key") UUID idempotencyKey,
            @Valid @RequestBody CustomerWalletTopUpRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Customer wallet credited",
                walletService.topUp(merchantId, customerUserId, idempotencyKey, request)));
    }
}
