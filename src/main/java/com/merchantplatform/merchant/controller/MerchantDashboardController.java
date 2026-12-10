package com.merchantplatform.merchant.controller;

import java.time.LocalDate;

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
import com.merchantplatform.merchant.dto.MerchantDashboardSummaryResponse;
import com.merchantplatform.merchant.dto.MerchantSalesReportResponse;
import com.merchantplatform.merchant.service.MerchantDashboardService;

@Validated
@Tag(name = "Merchant dashboard")
@RestController
@RequestMapping(ApiPaths.API_V1 + "/merchants/{merchantId}/dashboard")
public class MerchantDashboardController {

    private final MerchantDashboardService dashboardService;

    public MerchantDashboardController(MerchantDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @Operation(summary = "Get merchant dashboard customer, wallet, and sales summary")
    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<MerchantDashboardSummaryResponse>> summary(
            @PathVariable @Positive Long merchantId) {
        return ResponseEntity.ok(ApiResponse.success(
                dashboardService.summary(merchantId)));
    }

    @Operation(summary = "Get sales totals and transactions for today, a date, or a date range")
    @GetMapping("/sales")
    public ResponseEntity<ApiResponse<MerchantSalesReportResponse>> salesReport(
            @PathVariable @Positive Long merchantId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return ResponseEntity.ok(ApiResponse.success(dashboardService.salesReport(
                merchantId, date, fromDate, toDate)));
    }
}
