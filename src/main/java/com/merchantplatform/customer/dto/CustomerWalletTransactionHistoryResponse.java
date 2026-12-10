package com.merchantplatform.customer.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record CustomerWalletTransactionHistoryResponse(
        String transactionNumber,
        String transactionType,
        String referenceType,
        BigDecimal amount,
        String status,
        Instant transactionDate,
        String description,
        String transactionReferenceNumber,
        Long customerWalletId,
        Long walletOwnerUserId,
        Long merchantId,
        String merchantName,
        Long performedByUserId,
        String walletOwnerName,
        String performedByName,
        Long staffId,
        String staffName) {
}
