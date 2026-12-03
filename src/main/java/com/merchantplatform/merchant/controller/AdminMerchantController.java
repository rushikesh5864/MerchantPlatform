package com.merchantplatform.merchant.controller;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.merchantplatform.common.constants.ApiPaths;
import com.merchantplatform.common.response.ApiResponse;
import com.merchantplatform.common.response.PageResponse;
import com.merchantplatform.merchant.dto.MerchantResponse;
import com.merchantplatform.merchant.dto.MerchantStatusChangeRequest;
import com.merchantplatform.merchant.enums.MerchantStatus;
import com.merchantplatform.merchant.service.MerchantAdminService;

@Tag(name = "Platform administration")
@RestController
@RequestMapping(ApiPaths.API_V1 + "/admin/merchants")
@PreAuthorize("hasAuthority('MERCHANT_APPROVE')")
public class AdminMerchantController {

    private final MerchantAdminService adminService;

    public AdminMerchantController(MerchantAdminService adminService) {
        this.adminService = adminService;
    }

    @Operation(summary = "List merchants by status (default PENDING), oldest first")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<MerchantResponse>>> list(
            @RequestParam(defaultValue = "PENDING") MerchantStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(adminService.list(status, page, size)));
    }

    @Operation(summary = "Approve (ACTIVE), reject, suspend or reactivate a merchant")
    @PatchMapping("/{merchantId}/status")
    public ResponseEntity<ApiResponse<MerchantResponse>> changeStatus(@PathVariable Long merchantId,
                                                                      @Valid @RequestBody MerchantStatusChangeRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Merchant status updated", adminService.changeStatus(merchantId, request)));
    }
}
