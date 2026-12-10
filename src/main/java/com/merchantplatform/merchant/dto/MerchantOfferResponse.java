package com.merchantplatform.merchant.dto;

import com.merchantplatform.merchant.entity.MerchantOffer;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class MerchantOfferResponse {
    private Long id;
    private String title;
    private String description;
    private String service_name;
    private String offer_type;
    private BigDecimal discount_value;
    private BigDecimal minimum_purchase_amount;
    private BigDecimal maximum_discount_amount;
    private Integer buy_quantity;
    private Integer get_quantity;
    private String image_url;
    private LocalDateTime start_date;
    private LocalDateTime end_date;
    private String terms_conditions;
    private String status;
    private Long merchant_id;
}
