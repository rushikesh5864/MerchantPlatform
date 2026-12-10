package com.merchantplatform.merchant.controller;

import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.merchantplatform.common.constants.ApiPaths;
import com.merchantplatform.common.response.ApiResponse;
import com.merchantplatform.common.response.PageResponse;
import com.merchantplatform.merchant.dto.CustomerWalletTopUpRequest;
import com.merchantplatform.merchant.dto.CustomerWalletTopUpResponse;
import com.merchantplatform.merchant.dto.MerchantCustomerResponse;
import com.merchantplatform.merchant.service.MerchantCustomerQueryService;
import com.merchantplatform.merchant.service.MerchantCustomerWalletService;

@Validated
@Tag(name = "Merchant customers")
@RestController
@RequestMapping(ApiPaths.API_V1 + "/merchants/{merchantId}/customers")
public class MerchantCustomerWalletController {

    private final MerchantCustomerWalletService walletService;
    private final MerchantCustomerQueryService customerQueryService;

    public MerchantCustomerWalletController(MerchantCustomerWalletService walletService,
                                            MerchantCustomerQueryService customerQueryService) {
        this.walletService = walletService;
        this.customerQueryService = customerQueryService;
    }

    @Operation(summary = "List customers associated with a merchant")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<MerchantCustomerResponse>>> listCustomers(
            @PathVariable @Positive Long merchantId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "registrationDate") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDirection) {
        return ResponseEntity.ok(ApiResponse.success("Merchant customers",
                customerQueryService.listCustomers(merchantId, page, size, sortBy, sortDirection)));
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
