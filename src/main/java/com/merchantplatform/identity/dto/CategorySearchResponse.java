package com.merchantplatform.identity.dto;

import com.merchantplatform.common.enums.RecordStatus;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class CategorySearchResponse {
    Long id;
    String code;
    String name;
    String description;
    String status;
}
