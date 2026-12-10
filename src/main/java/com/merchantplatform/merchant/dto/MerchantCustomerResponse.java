package com.merchantplatform.merchant.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record MerchantCustomerResponse(
        Long customerId,
        Long customerUserId,
        String name,
        String mobileNumber,
        BigDecimal walletBalance,
        Instant registrationDate) {
}
