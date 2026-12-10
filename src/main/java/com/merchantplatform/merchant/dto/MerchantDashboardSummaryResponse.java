package com.merchantplatform.merchant.dto;

import java.math.BigDecimal;

public record MerchantDashboardSummaryResponse(
        long totalCustomerCount,
        BigDecimal walletBalance,
        BigDecimal totalSales,
        String currency) {
}
