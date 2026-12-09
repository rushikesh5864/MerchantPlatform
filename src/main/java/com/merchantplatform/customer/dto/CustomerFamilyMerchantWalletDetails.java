package com.merchantplatform.customer.dto;

import java.math.BigDecimal;

public interface CustomerFamilyMerchantWalletDetails {

    String getCustomerFamilyId();
    String getUserId();
    String getRelationship();
    String getRole();
    Long getWalletAccountId();
    Long getWalletOwnerUserId();
    BigDecimal getBalance();
    String getCurrency();
    String getMerchantId();
    String getMerchantCode();
    String getBusinessName();
    String getMobileNo();
    String getBusinessDescription();
    String getStatus();


}
