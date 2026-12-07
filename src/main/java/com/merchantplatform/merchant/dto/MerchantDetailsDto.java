package com.merchantplatform.merchant.dto;

import com.merchantplatform.merchant.enums.MerchantStatus;

@lombok.Data
@lombok.NoArgsConstructor
@lombok.AllArgsConstructor
public class MerchantDetailsDto {

    private Long id;
    private Long categoryId;
    private String merchantCode;
    private Long ownerUserId;
    private String businessName;
    private String businessDescription;
    private String mobileNumber;
    private String email;
    private MerchantStatus status;
}
