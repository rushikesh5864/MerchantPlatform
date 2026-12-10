package com.merchantplatform.customer.dto;

public record CustomerSearchResponse(
        String name,
        String customerCode,
        String gender,
        String dob,
        String status,
        String mobileNumber,
        Long userId)
{
}
