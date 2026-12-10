package com.merchantplatform.wallet.repository;

import java.math.BigDecimal;

public interface CustomerWalletVisibilityRow {
    String getWalletView();
    Long getCustomerFamilyId();
    String getFamilyName();
    Long getFamilyOwnerUserId();
    Long getWalletAccountId();
    Long getWalletOwnerUserId();
    String getWalletOwnerName();
    Long getMerchantId();
    String getMerchantCode();
    String getBusinessName();
    String getAccountType();
    BigDecimal getBalance();
    String getCurrency();
}
