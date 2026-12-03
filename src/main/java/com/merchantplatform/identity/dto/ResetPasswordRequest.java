package com.merchantplatform.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ResetPasswordRequest(
        @NotBlank @Pattern(regexp = ValidationPatterns.MOBILE_INPUT, message = "must be a valid mobile number")
        String mobileNumber,
        @NotBlank @Pattern(regexp = ValidationPatterns.OTP, message = "must be the numeric OTP")
        String otp,
        @NotBlank @Pattern(regexp = ValidationPatterns.PASSWORD, message = ValidationPatterns.PASSWORD_MESSAGE)
        String newPassword) {

    @Override
    public String toString() {
        return "ResetPasswordRequest[redacted]";
    }
}
