package com.merchantplatform.merchant.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import com.merchantplatform.identity.dto.ValidationPatterns;

/**
 * Owner adds a staff member. No password is set here: the staff member activates their own login with an
 * OTP (new number) or accepts the invitation from their existing account.
 *
 * @param role MERCHANT_MANAGER or MERCHANT_CASHIER
 */
public record StaffCreateRequest(
        @NotBlank @Pattern(regexp = ValidationPatterns.MOBILE_INPUT, message = "must be a valid mobile number")
        String mobileNumber,
        @NotBlank @Size(max = 100)
        String firstName,
        @Size(max = 100)
        String lastName,
        @Email @Size(max = 255)
        String email,
        @NotBlank @Pattern(regexp = ValidationPatterns.PIN, message = ValidationPatterns.PIN_MESSAGE)
        String pin,
        @Pattern(regexp = "^(MERCHANT_MANAGER|MERCHANT_CASHIER)$",
                message = "must be MERCHANT_MANAGER or MERCHANT_CASHIER")
        String role) {

    public StaffCreateRequest {
        if (role == null) {
            role = "MERCHANT_CASHIER";
        }
    }

    @Override
    public String toString() {
        return "StaffCreateRequest[redacted]";
    }
}
