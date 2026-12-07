package com.merchantplatform.customer.controller;

import java.time.Instant;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.merchantplatform.common.constants.ApiPaths;
import com.merchantplatform.common.response.ApiResponse;
import com.merchantplatform.common.response.PageResponse;
import com.merchantplatform.customer.dto.CustomerWalletTransactionHistoryResponse;
import com.merchantplatform.wallet.service.WalletTransactionHistoryService;

@Validated
@Tag(name = "Customer wallet")
@RestController
@RequestMapping(ApiPaths.API_V1 + "/me/wallet/transactions")
@PreAuthorize("hasAuthority('WALLET_VIEW_OWN')")
public class CustomerWalletTransactionHistoryController {

    private final WalletTransactionHistoryService historyService;

    public CustomerWalletTransactionHistoryController(WalletTransactionHistoryService historyService) {
        this.historyService = historyService;
    }

    @Operation(summary = "Get the authenticated customer's paginated wallet transaction history")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<CustomerWalletTransactionHistoryResponse>>> history(
            @RequestParam(required = false) String transactionType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant toDate,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(ApiResponse.success(historyService.customerHistory(
                transactionType, status, fromDate, toDate, page, size)));
    }
}
