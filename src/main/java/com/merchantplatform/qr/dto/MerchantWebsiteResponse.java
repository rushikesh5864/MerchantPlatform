package com.merchantplatform.qr.dto;

import com.merchantplatform.merchant.dto.AddressResponse;
import com.merchantplatform.merchant.dto.MerchantDto;
import com.merchantplatform.merchant.dto.MerchantWebsiteSectionResponse;
import lombok.*;

import java.util.List;

@Data
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class MerchantWebsiteResponse {
    MerchantDto merchantDto;
    AddressResponse addressResponse;
    List<MerchantWebsiteSectionResponse> merchantWebsiteSectionList;
}
