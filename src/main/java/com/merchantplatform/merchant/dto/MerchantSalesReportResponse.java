package com.merchantplatform.merchant.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record MerchantSalesReportResponse(
        LocalDate fromDate,
        LocalDate toDate,
        BigDecimal totalSales,
        long transactionCount,
        List<MerchantDailySalesResponse> dailySales) {
}
