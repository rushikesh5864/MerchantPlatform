package com.merchantplatform.merchant.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record MerchantWalletTransactionHistoryResponse(
        String transactionNumber,
        String transactionType,
        String referenceType,
        BigDecimal amount,
        String status,
        Instant transactionDate,
        String description,
        String transactionReferenceNumber,
        String paymentMethod,
        boolean guestTransaction,
        Long customerUserId,
        String customerName,
        String customerMobileNumber,
        Long walletOwnerUserId,
        String walletOwnerName,
        Long performedByUserId,
        String performedByName,
        Long staffId,
        String staffName) {
}
