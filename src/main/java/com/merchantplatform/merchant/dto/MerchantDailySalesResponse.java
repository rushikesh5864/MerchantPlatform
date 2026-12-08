package com.merchantplatform.merchant.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MerchantDailySalesResponse(
        LocalDate date,
        long transactionCount,
        BigDecimal totalSales) {
}
