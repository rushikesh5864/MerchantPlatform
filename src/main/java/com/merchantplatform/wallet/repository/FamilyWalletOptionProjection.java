package com.merchantplatform.wallet.repository;

import java.math.BigDecimal;

public interface FamilyWalletOptionProjection {
    Long getWalletAccountId();
    Long getMerchantId();
    String getMerchantCode();
    String getBusinessName();
    String getAccountType();
    BigDecimal getBalance();
    String getCurrency();
}
