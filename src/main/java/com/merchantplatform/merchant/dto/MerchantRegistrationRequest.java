package com.merchantplatform.merchant.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import com.merchantplatform.identity.dto.ValidationPatterns;

/**
 * New merchant owner (login account) plus the business. The owner's mobile number must be verified with
 * an OTP requested for purpose REGISTER.
 */
public record MerchantRegistrationRequest(
        @NotBlank @Pattern(regexp = ValidationPatterns.MOBILE_INPUT, message = "must be a valid mobile number")
        String mobileNumber,
//        @NotBlank @Pattern(regexp = ValidationPatterns.OTP, message = "must be the numeric OTP")
//        String otp,
        @NotBlank @Size(max = 100)
        String firstName,
        @Size(max = 100)
        String lastName,
        @Email @Size(max = 255)
        String email,
        @NotBlank @Pattern(regexp = ValidationPatterns.PIN, message = ValidationPatterns.PIN_MESSAGE)
        String password,
        @NotNull @Valid
        BusinessDetailsRequest business)
//        @Email @Size(max = 7)
//        String gender,
//        @Email @Size(max = 10)
//        String dob)
        {

    @Override
    public String toString() {
        return "MerchantRegistrationRequest[redacted]";
    }
}
