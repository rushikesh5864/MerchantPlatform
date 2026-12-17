package com.merchantplatform.merchant.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import com.merchantplatform.identity.dto.ValidationPatterns;

/**
 * The business being registered.
 *
 * @param categoryCode        a code from {@code GET /api/v1/merchant-categories}
 * @param businessMobileNumber business contact number; defaults to the owner's mobile number
 * @param address             optional primary address
 */
public record BusinessDetailsRequest(
        @NotBlank @Size(max = 200)
        String businessName,
        @Size(max = 2000)
        String businessDescription,
        @NotBlank @Size(max = 50)
        String categoryCode,
        @Pattern(regexp = ValidationPatterns.MOBILE_INPUT, message = "must be a valid mobile number")
        String businessMobileNumber,
        @Email @Size(max = 255)
        String businessEmail,
        @Valid
        AddressRequest address,
        String reviewRatingLink) {
}
