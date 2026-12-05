package com.merchantplatform.identity.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CustomerRegistrationRequest(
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
        @Size(max = 150)
        String area,
        @Pattern(regexp = ValidationPatterns.PINCODE, message = "must be a valid pincode")
        String pincode,
        @Size(max = 7)
        String gender,
        @Size(max = 10)
        String dob)


{

    @Override
    public String toString() {
        return "CustomerRegistrationRequest[redacted]";
    }
}
