package com.merchantplatform.customer.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record CustomerWalletTransferResponse(
        String transactionNumber,
        Long merchantId,
        Long customerWalletId,
        Long walletOwnerUserId,
        Long performedByUserId,
        BigDecimal amount,
        String currency,
        String customerTransactionType,
        String merchantTransactionType,
        String status,
        BigDecimal customerBalanceBefore,
        BigDecimal customerBalanceAfter,
        BigDecimal merchantBalanceBefore,
        BigDecimal merchantBalanceAfter,
        String paymentMethod,
        Instant createdAt,
        Long staffId) {
}
