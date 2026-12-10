package com.merchantplatform.merchant.controller;

import java.time.Instant;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.merchantplatform.common.constants.ApiPaths;
import com.merchantplatform.common.response.ApiResponse;
import com.merchantplatform.common.response.PageResponse;
import com.merchantplatform.merchant.dto.MerchantWalletTransactionHistoryResponse;
import com.merchantplatform.wallet.service.WalletTransactionHistoryService;

@Validated
@Tag(name = "Merchant wallet")
@RestController
@RequestMapping(ApiPaths.API_V1 + "/merchants/{merchantId}/wallet/transactions")
public class MerchantWalletTransactionHistoryController {

    private final WalletTransactionHistoryService historyService;

    public MerchantWalletTransactionHistoryController(WalletTransactionHistoryService historyService) {
        this.historyService = historyService;
    }

    @Operation(summary = "Get a merchant's paginated wallet transaction history")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<MerchantWalletTransactionHistoryResponse>>> history(
            @PathVariable @Positive Long merchantId,
            @RequestParam(required = false) String transactionType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant toDate,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(ApiResponse.success(historyService.merchantHistory(
                merchantId, transactionType, status, fromDate, toDate, page, size)));
    }

    @Operation(summary = "Get a merchant's paginated transaction history for a customer")
    @GetMapping("/customers/{customerUserId}")
    public ResponseEntity<ApiResponse<PageResponse<MerchantWalletTransactionHistoryResponse>>> customerHistory(
            @PathVariable @Positive Long merchantId,
            @PathVariable @Positive Long customerUserId,
            @RequestParam(required = false) String transactionType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant toDate,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(ApiResponse.success(historyService.merchantCustomerHistory(
                merchantId, customerUserId, transactionType, status, fromDate, toDate, page, size)));
    }
}
