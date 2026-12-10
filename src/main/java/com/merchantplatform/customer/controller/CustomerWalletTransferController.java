package com.merchantplatform.customer.controller;

import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.merchantplatform.common.constants.ApiPaths;
import com.merchantplatform.common.response.ApiResponse;
import com.merchantplatform.customer.dto.CustomerWalletTransferRequest;
import com.merchantplatform.customer.dto.CustomerWalletTransferResponse;
import com.merchantplatform.security.SecurityUtils;
import com.merchantplatform.wallet.service.CustomerWalletTransferService;

@Validated
@Tag(name = "Customer wallet")
@RestController
@RequestMapping(ApiPaths.API_V1 + "/me/wallet")
@PreAuthorize("hasAuthority('WALLET_PAY')")
public class CustomerWalletTransferController {

    private final CustomerWalletTransferService transferService;

    public CustomerWalletTransferController(CustomerWalletTransferService transferService) {
        this.transferService = transferService;
    }

    @Operation(summary = "Pay a merchant from the customer's own or explicitly shared family wallet")
    @PostMapping("/merchants/{merchantId}/transfers")
    public ResponseEntity<ApiResponse<CustomerWalletTransferResponse>> transfer(
            @PathVariable @Positive Long merchantId,
            @RequestHeader("Idempotency-Key") UUID idempotencyKey,
            @Valid @RequestBody CustomerWalletTransferRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Transfer completed",
                transferService.transfer(SecurityUtils.currentUserId(), merchantId, idempotencyKey, request)));
    }

    @Operation(summary = "Get a transfer owned by the authenticated customer")
    @GetMapping("/transfers/{transactionNumber}")
    public ResponseEntity<ApiResponse<CustomerWalletTransferResponse>> getTransfer(
            @PathVariable String transactionNumber) {
        return ResponseEntity.ok(ApiResponse.success(
                transferService.getTransfer(SecurityUtils.currentUserId(), transactionNumber)));
    }
}
