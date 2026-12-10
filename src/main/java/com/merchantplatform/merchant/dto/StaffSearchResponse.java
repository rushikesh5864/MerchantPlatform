package com.merchantplatform.merchant.dto;

public record StaffSearchResponse(
        String mobileNumber,
        String name,
        String dob,
        String gender,
        Long merchantId,
        String status,
        String role
) {
}
