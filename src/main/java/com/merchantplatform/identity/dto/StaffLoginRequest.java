package com.merchantplatform.identity.dto;

import com.fasterxml.jackson.annotation.JsonAlias;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record StaffLoginRequest(
        @NotBlank @Pattern(regexp = ValidationPatterns.MOBILE_INPUT, message = "must be a valid mobile number")
        String mobileNumber,
        @JsonAlias("password") @NotBlank @Size(max = 128)
        String pin) {

    @Override
    public String toString() {
        return "StaffLoginRequest[redacted]";
    }
}
