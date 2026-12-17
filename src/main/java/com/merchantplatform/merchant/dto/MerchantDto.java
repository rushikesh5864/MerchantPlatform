package com.merchantplatform.merchant.dto;

import com.merchantplatform.merchant.entity.Merchant;
import com.merchantplatform.merchant.enums.MerchantStatus;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class MerchantDto {

    private Long merchantId;
    private Long categoryId;
    private Long ownerId;

    private String mobileNumber;
    private String businessName;
    private String businessDescription;
    private String email;
    private MerchantStatus status;
    private String merchantCode;
    private String qrCodePath;

    private String reviewRatingLink;

    public MerchantDto(Long id, Long categoryId, Long ownerUserId, String mobileNumber, String businessName,
                       String businessDescription, String email, MerchantStatus status, String merchantCode,
                       String qrCodePath) {

    }

    //AddressResponse addressResponse;
}
