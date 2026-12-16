package com.merchantplatform.merchant.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.merchantplatform.common.constants.ApiPaths;
import com.merchantplatform.common.response.ApiResponse;
import com.merchantplatform.common.response.PageResponse;
import com.merchantplatform.merchant.dto.MerchantWalletTransactionHistoryResponse;
import com.merchantplatform.merchant.dto.StaffCreateRequest;
import com.merchantplatform.merchant.dto.StaffDetailsResponse;
import com.merchantplatform.merchant.dto.StaffListResponse;
import com.merchantplatform.merchant.dto.StaffSearchResponse;
import com.merchantplatform.merchant.dto.StaffResponse;
import com.merchantplatform.merchant.dto.StaffUpdateRequest;
import com.merchantplatform.merchant.enums.StaffStatus;
import com.merchantplatform.merchant.service.StaffService;
import com.merchantplatform.wallet.service.WalletTransactionHistoryService;

import java.util.List;

/**
 * Staff management for a merchant. Requires the STAFF_MANAGE permission at that merchant (the owner).
 */
@Tag(name = "Merchant staff")
@RestController
@Validated
@RequestMapping(ApiPaths.API_V1 + "/merchants/{merchantId}/staff")
public class StaffController {

    private final StaffService staffService;
    private final WalletTransactionHistoryService historyService;

    public StaffController(StaffService staffService, WalletTransactionHistoryService historyService) {
        this.staffService = staffService;
        this.historyService = historyService;
    }

    @Operation(summary = "Add a staff member (MERCHANT_MANAGER or MERCHANT_CASHIER); merchant must be approved")
    @PostMapping
    public ResponseEntity<ApiResponse<StaffResponse>> add(@PathVariable Long merchantId,
                                                          @Valid @RequestBody StaffCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Staff member added", staffService.addStaff(merchantId, request)));
    }

    @Operation(summary = "List staff (newest first), optionally by status")
    @GetMapping
    public ResponseEntity<ApiResponse<StaffListResponse>> list(@PathVariable Long merchantId,
                                                               @RequestParam(required = false) StaffStatus status,
                                                               @RequestParam(defaultValue = "0") int page,
                                                               @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(staffService.listStaff(merchantId, status, page, size)));
    }

    @Operation(summary = "Get staff details and profile photo; present is false when the staff member is absent")
    @GetMapping("/{staffId}")
    public ResponseEntity<ApiResponse<StaffDetailsResponse>> get(@PathVariable Long merchantId,
                                                                 @PathVariable Long staffId) {
        return ResponseEntity.ok(ApiResponse.success(staffService.getStaff(merchantId, staffId)));
    }

    @Operation(summary = "Get a staff member's paginated transaction history")
    @GetMapping("/{staffId}/transactions")
    public ResponseEntity<ApiResponse<PageResponse<MerchantWalletTransactionHistoryResponse>>> transactionHistory(
            @PathVariable @Positive Long merchantId,
            @PathVariable @Positive Long staffId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(ApiResponse.success(
                historyService.merchantStaffHistory(merchantId, staffId, page, size)));
    }

    @Operation(summary = "Change a staff member's role, or remove their access (status INACTIVE)")
    @PatchMapping("/{staffId}")
    public ResponseEntity<ApiResponse<StaffResponse>> update(@PathVariable Long merchantId, @PathVariable Long staffId,
                                                             @Valid @RequestBody StaffUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Staff member updated",
                staffService.updateStaff(merchantId, staffId, request)));
    }

    @Operation(summary = "Search staff by name or phone number agains the merchant's staff")
    @GetMapping("/search")
    public ResponseEntity<ApiResponse<Page<StaffSearchResponse>>> searchStaff(
            @RequestParam String search, @PathVariable Long merchantId, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success(staffService.searchStaff(search, merchantId, page, size)));
    }
}
