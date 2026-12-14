package com.merchantplatform.merchant.dto;

import lombok.*;
import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BusinessHolidayResponse {

    private Long id;

    private LocalDate holidayDate;

    private String holidayName;

    private boolean closed;

    private LocalTime openingTime;

    private LocalTime closingTime;
}
