package com.merchantplatform.merchant.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record MerchantOfferRequest(
         String title,
         String description,
         String serviceName,
         String offerType,
         BigDecimal discountValue,
         BigDecimal minimumPurchaseAmount,
         BigDecimal maximumDiscountAmount,
         Integer buyQuantity,
         Integer getQuantity,
         String imageUrl,
         LocalDateTime startDate,
         LocalDateTime endDate,
         String termsConditions,
         String status,
         Long merchantId
) {
}
