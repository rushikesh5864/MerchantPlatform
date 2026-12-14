package com.merchantplatform.merchant.entity;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WebsiteImage {

    private String imageName;
    private String imageUrl;
    private String contentType;
    private Integer displayOrder;
}
