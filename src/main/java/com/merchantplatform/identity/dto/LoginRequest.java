package com.merchantplatform.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank @Pattern(regexp = ValidationPatterns.MOBILE_INPUT, message = "must be a valid mobile number")
        String mobileNumber,
        @NotBlank @Size(max = 128)
        String password) {

    @Override
    public String toString() {
        return "LoginRequest[redacted]";
    }
}
