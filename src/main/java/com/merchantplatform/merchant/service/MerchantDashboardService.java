package com.merchantplatform.merchant.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.common.exception.BusinessValidationException;
import com.merchantplatform.common.exception.ResourceNotFoundException;
import com.merchantplatform.merchant.dto.MerchantDailySalesResponse;
import com.merchantplatform.merchant.dto.MerchantDashboardSummaryResponse;
import com.merchantplatform.merchant.dto.MerchantSalesReportResponse;
import com.merchantplatform.wallet.repository.MerchantWalletRepository;
import com.merchantplatform.wallet.repository.MerchantWalletTransactionRepository;

@Service
public class MerchantDashboardService {

    private static final String CUSTOMER_VIEW = "CUSTOMER_VIEW";
    private static final ZoneId BUSINESS_TIME_ZONE = ZoneId.of("Asia/Kolkata");

    private final MerchantAccessService accessService;
    private final MerchantWalletRepository merchantWalletRepository;
    private final MerchantWalletTransactionRepository transactionRepository;

    public MerchantDashboardService(MerchantAccessService accessService,
                                    MerchantWalletRepository merchantWalletRepository,
                                    MerchantWalletTransactionRepository transactionRepository) {
        this.accessService = accessService;
        this.merchantWalletRepository = merchantWalletRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional(readOnly = true)
    public MerchantDashboardSummaryResponse summary(Long merchantId) {
        accessService.requirePermission(merchantId, CUSTOMER_VIEW);
        return merchantWalletRepository.findDashboardSummary(merchantId)
                .map(summary -> new MerchantDashboardSummaryResponse(
                        summary.getTotalCustomerCount(), summary.getWalletBalance(),
                        summary.getTotalSales(), summary.getCurrency().trim()))
                .orElseThrow(() -> new ResourceNotFoundException("Merchant wallet not found"));
    }

    @Transactional(readOnly = true)
    public MerchantSalesReportResponse salesReport(Long merchantId, LocalDate date, LocalDate fromDate,
                                                   LocalDate toDate) {
        accessService.requirePermission(merchantId, CUSTOMER_VIEW);
        DateRange dateRange = normalizeDateRange(date, fromDate, toDate);
        Instant fromInstant = dateRange.fromDate().atStartOfDay(BUSINESS_TIME_ZONE).toInstant();
        Instant toInstantExclusive = dateRange.toDate().plusDays(1).atStartOfDay(BUSINESS_TIME_ZONE).toInstant();

        List<MerchantDailySalesResponse> dailySales = transactionRepository
                .findDailySales(merchantId, fromInstant, toInstantExclusive, BUSINESS_TIME_ZONE.getId()).stream()
                .map(row -> new MerchantDailySalesResponse(
                        row.getSaleDate(), row.getTransactionCount(), row.getTotalSales()))
                .toList();
        BigDecimal totalSales = dailySales.stream().map(MerchantDailySalesResponse::totalSales)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long transactionCount = dailySales.stream()
                .mapToLong(MerchantDailySalesResponse::transactionCount).sum();

        return new MerchantSalesReportResponse(dateRange.fromDate(), dateRange.toDate(),
                totalSales, transactionCount, dailySales);
    }

    private static DateRange normalizeDateRange(LocalDate date, LocalDate fromDate, LocalDate toDate) {
        if (date != null && (fromDate != null || toDate != null)) {
            throw new BusinessValidationException("Use date or fromDate/toDate, not both");
        }
        LocalDate start = date != null ? date : fromDate;
        LocalDate end = date != null ? date : toDate;
        if (start == null && end == null) {
            start = LocalDate.now(BUSINESS_TIME_ZONE);
            end = start;
        } else if (start == null) {
            start = end;
        } else if (end == null) {
            end = start;
        }
        if (start.isAfter(end)) {
            throw new BusinessValidationException("fromDate must be earlier than or equal to toDate");
        }
        if (end.equals(LocalDate.MAX)) {
            throw new BusinessValidationException("toDate is outside the supported range");
        }
        return new DateRange(start, end);
    }

    private record DateRange(LocalDate fromDate, LocalDate toDate) {
    }
}
