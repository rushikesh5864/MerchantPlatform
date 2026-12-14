package com.merchantplatform.merchant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class WebsiteSectionStatusRequest {

    @NotBlank
    private String status;
}
