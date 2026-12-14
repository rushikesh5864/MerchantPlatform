package com.merchantplatform.wallet.dto;

import java.math.BigDecimal;

public record CustomerMerchantWalletResponse(
        String walletType,
        Long customerFamilyId,
        String familyName,
        Long familyOwnerUserId,
        Long walletAccountId,
        Long walletOwnerUserId,
        String walletOwnerName,
        Long merchantId,
        String merchantCode,
        String merchantName,
        String accountType,
        BigDecimal balance,
        String currency) {
}
