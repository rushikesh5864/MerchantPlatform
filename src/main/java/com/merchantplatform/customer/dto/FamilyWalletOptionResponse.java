package com.merchantplatform.customer.dto;

import java.math.BigDecimal;

public record FamilyWalletOptionResponse(
        Long walletAccountId,
        Long merchantId,
        String merchantCode,
        String businessName,
        String accountType,
        BigDecimal balance,
        String currency
) {}
