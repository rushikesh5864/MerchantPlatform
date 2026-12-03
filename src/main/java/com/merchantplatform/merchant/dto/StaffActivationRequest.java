package com.merchantplatform.merchant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import com.merchantplatform.identity.dto.ValidationPatterns;

/**
 * A staff member added by a merchant sets their own password, proving the number with an OTP
 * requested for purpose STAFF_ACTIVATION.
 */
public record StaffActivationRequest(
        @NotBlank @Pattern(regexp = ValidationPatterns.MOBILE_INPUT, message = "must be a valid mobile number")
        String mobileNumber,
        @NotBlank @Pattern(regexp = ValidationPatterns.OTP, message = "must be the numeric OTP")
        String otp,
        @NotBlank @Pattern(regexp = ValidationPatterns.PASSWORD, message = ValidationPatterns.PASSWORD_MESSAGE)
        String password) {

    @Override
    public String toString() {
        return "StaffActivationRequest[redacted]";
    }
}
