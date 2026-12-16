package com.merchantplatform.merchant.entity;

import lombok.*;
import org.springframework.beans.factory.annotation.Value;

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
