package com.merchantplatform.merchant.dto;

import jakarta.validation.constraints.*;
import lombok.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MerchantWebsiteSectionRequest {

    @NotBlank(message = "Section header is required")
    @Size(max = 200)
    private String sectionHeader;

    @NotBlank(message = "Section type is required")
    private String sectionType;

    @Size(max = 2000)
    private String sectionDescription;

    @NotBlank(message = "Alignment is required")
    @Pattern(
            regexp = "HORIZONTAL|VERTICAL",
            message = "Alignment must be HORIZONTAL or VERTICAL"
    )
    private String alignment;

    @Min(1)
    private Integer displayOrder;

    private List<MultipartFile> images;
}
