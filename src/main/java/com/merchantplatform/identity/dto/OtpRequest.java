package com.merchantplatform.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import com.merchantplatform.identity.enums.OtpPurpose;

public record OtpRequest(
        @NotBlank @Pattern(regexp = ValidationPatterns.MOBILE_INPUT, message = "must be a valid mobile number")
        String mobileNumber,
        @NotNull
        OtpPurpose purpose) {
}
