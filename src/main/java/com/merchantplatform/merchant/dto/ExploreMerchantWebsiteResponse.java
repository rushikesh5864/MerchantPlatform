package com.merchantplatform.merchant.dto;

import lombok.*;
import java.util.List;

@Data
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ExploreMerchantWebsiteResponse {
    MerchantDto merchantDto;
    AddressResponse addressResponse;
    List<MerchantOfferDto> merchantOfferDtoList;
}
