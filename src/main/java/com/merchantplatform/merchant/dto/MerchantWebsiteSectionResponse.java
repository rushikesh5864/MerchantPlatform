package com.merchantplatform.merchant.dto;

import com.merchantplatform.merchant.entity.WebsiteImage;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.List;

@Getter
@Builder
public class MerchantWebsiteSectionResponse {

    private Long id;
    private Long merchantId;
    private String sectionHeader;
    private String sectionType;
    private String sectionDescription;
    private String alignment;
    private Integer displayOrder;
    private String status;
    //private List<WebsiteImage> images;
    private List<WebsiteImageResponse> images;
    private String createdBy;
    private Instant createdAt;
    private String updatedBy;
    private Instant updatedAt;
}
