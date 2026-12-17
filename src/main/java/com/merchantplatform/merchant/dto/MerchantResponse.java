package com.merchantplatform.merchant.dto;

import java.time.Instant;

/**
 * Merchant details as members and administrators see them.
 */
public record MerchantResponse(
        Long id,
        String merchantCode,
        String businessName,
        String businessDescription,
        String categoryCode,
        String categoryName,
        String mobileNumber,
        String email,
        String status,
        AddressResponse primaryAddress,
        Instant createdAt,
        String reviewRatingLink) {
}
