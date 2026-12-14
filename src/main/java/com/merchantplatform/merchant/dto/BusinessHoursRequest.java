package com.merchantplatform.merchant.dto;

import lombok.*;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BusinessHoursRequest {

    private List<BusinessDayRequest> weeklyHours;
}