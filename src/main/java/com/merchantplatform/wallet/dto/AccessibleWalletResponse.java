package com.merchantplatform.wallet.dto;

import java.math.BigDecimal;

public record AccessibleWalletResponse(
        Long walletOwnerId,
        String walletOwnerName,
        String familyName,
        String merchantName,
        BigDecimal balance,
        String currency,
        String walletType) {
}
