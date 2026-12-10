package com.merchantplatform.wallet.dto;

import java.math.BigDecimal;

public record CustomerWalletVisibilityResponse(
        String walletView,
        Long customerFamilyId,
        String familyName,
        Long familyOwnerUserId,
        String familyRole,
        Long walletAccountId,
        Long walletOwnerUserId,
        Long merchantId,
        String merchantCode,
        String businessName,
        String accountType,
        BigDecimal balance,
        String currency
) {}
