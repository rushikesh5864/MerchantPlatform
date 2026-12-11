package com.merchantplatform.customer.dto;

import java.math.BigDecimal;

public interface CustomerMerchantResponse {
    String getMerchantCode();
    String getBusinessName();
    String getMobileNo();
    String getBusinessDescription();
    String getStatus();
    BigDecimal getBalance();
    String getAccountType();
    Long getWalletAccountId();
    Long getMerchantId();
}
