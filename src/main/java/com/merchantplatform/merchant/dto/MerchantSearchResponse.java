package com.merchantplatform.merchant.dto;

public record MerchantSearchResponse(
        String merchantCode,
        String businessName,
        String businessDescription,
        String mobileNumber,
        String status) {
}
