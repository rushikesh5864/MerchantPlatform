package com.merchantplatform.merchant.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WebsiteImageResponse {

    private String imageName;

    private String imageUrl;

    // NEW: Actual image content in Base64 format
    private String imageBase64;

    private String contentType;

    private Integer displayOrder;
}
