package com.merchantplatform.merchant.controller;

import com.merchantplatform.merchant.dto.*;
import com.merchantplatform.merchant.service.MerchantBusinessHoursService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

        import java.util.List;

@RestController
@RequestMapping("/api/v1/merchant/business-hours")
@RequiredArgsConstructor
public class MerchantBusinessHoursController {

    private final MerchantBusinessHoursService service;

    @Operation(summary = "Save weekly business hours for merchant")
    @PutMapping("/{merchantId}/weekly")
    public ResponseEntity<ApiResponse<List<BusinessHoursResponse>>>
    saveWeeklyHours(
            @PathVariable Long merchantId,
            @RequestBody BusinessHoursRequest request) {

        return ResponseEntity.ok(ApiResponse.success(
                "Weekly business hours saved successfully",
                service.saveWeeklyHours(merchantId, request)));
    }

    @Operation(summary = "Get weekly business hours for merchant")
    @GetMapping("/{merchantId}/weekly")
    public ResponseEntity<ApiResponse<List<BusinessHoursResponse>>>
    getWeeklyHours(@PathVariable Long merchantId) {

        return ResponseEntity.ok(ApiResponse.success(
                "Weekly business hours fetched successfully",
                service.getWeeklyHours(merchantId)));
    }

    @Operation(summary = "Add holiday for merchant")
    @PostMapping("/{merchantId}/holidays")
    public ResponseEntity<ApiResponse<BusinessHolidayResponse>>
    addHoliday(
            @PathVariable Long merchantId,
            @RequestBody BusinessHolidayRequest request) {

        return ResponseEntity.ok(ApiResponse.success(
                "Holiday added successfully",
                service.addHoliday(merchantId, request)));
    }

    @Operation(summary = "Get holidays for merchant")
    @GetMapping("/{merchantId}/holidays")
    public ResponseEntity<ApiResponse<List<BusinessHolidayResponse>>>
    getHolidays(@PathVariable Long merchantId) {

        return ResponseEntity.ok(ApiResponse.success(
                "Holidays fetched successfully",
                service.getHolidays(merchantId)));
    }

    @Operation(summary = "Delete holiday for merchant")
    @DeleteMapping("/{merchantId}/holidays/{holidayId}")
    public ResponseEntity<ApiResponse<Void>> deleteHoliday(
            @PathVariable Long merchantId,
            @PathVariable Long holidayId) {

        service.deleteHoliday(merchantId, holidayId);

        return ResponseEntity.ok(ApiResponse.success(
                "Holiday deleted successfully", null));
    }
}