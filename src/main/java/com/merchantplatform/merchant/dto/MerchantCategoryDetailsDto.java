package com.merchantplatform.merchant.dto;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@ToString
public class MerchantCategoryDetailsDto {
    private Long categoryId;
    private Long ownerUserId;
    private String businessName;
    private String businessDescription;
    private String mobileNumber;
    private String status;
    private String merchantCode;
    private String categoryCode;
    private String categoryName;
    private String categoryDescription;
}
