package com.merchantplatform.merchant.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MerchantOfferDto{

    private String title;
    private String serviceName;
    private String offerType;

    private BigDecimal discountValue;
    private BigDecimal minimumPurchaseAmount;
    private BigDecimal maximumDiscountAmount;

    private Integer buyQuantity;
    private Integer getQuantity;

    private String imageUrl;

    private Instant startDate;
    private Instant endDate;

    private String termsConditions;

}
