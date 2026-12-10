package com.merchantplatform.merchant.dto;

import java.math.BigDecimal;

public record CustomerWalletTopUpResponse(
        String transactionNumber,
        String promotionalBonusTransactionNumber,
        Long merchantId,
        Long customerUserId,
        Long customerWalletId,
        BigDecimal amount,
        BigDecimal promotionalBonus,
        BigDecimal totalCredited,
        String currency,
        BigDecimal customerBalanceBefore,
        BigDecimal customerBalanceAfter,
        BigDecimal merchantBalanceBefore,
        BigDecimal merchantBalanceAfter,
        String transactionType,
        String paymentMethod) {
}
