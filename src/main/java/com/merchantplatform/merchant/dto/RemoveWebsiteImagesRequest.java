package com.merchantplatform.merchant.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class RemoveWebsiteImagesRequest {

    @NotEmpty(message = "Provide at least one image name")
    private List<String> imageNames;
}
