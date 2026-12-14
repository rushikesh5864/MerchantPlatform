package com.merchantplatform.merchant.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record GuestCheckoutResponse(
        String transactionNumber,
        Long merchantId,
        boolean guestTransaction,
        BigDecimal amount,
        String currency,
        String status,
        String paymentMethod,
        Instant transactionDate,
        Long staffId,
        BigDecimal merchantBalanceBefore,
        BigDecimal merchantBalanceAfter,
        Long customerUserId,
        Long customerWalletId,
        BigDecimal customerBalanceBefore,
        BigDecimal customerBalanceAfter) {
}
