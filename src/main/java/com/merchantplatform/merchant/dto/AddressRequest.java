package com.merchantplatform.merchant.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Primary business address. Lengths and precision follow {@code merchant_addresses}.
 */
public record AddressRequest(
        @NotBlank @Size(max = 255)
        String addressLine1,
        @Size(max = 255)
        String addressLine2,
        @NotBlank @Size(max = 100)
        String city,
        @NotBlank @Size(max = 100)
        String state,
        @NotBlank @Pattern(regexp = "^[0-9A-Za-z\\- ]{3,20}$", message = "must be a valid pincode")
        String pincode,
        @DecimalMin("-90") @DecimalMax("90") @Digits(integer = 3, fraction = 7)
        BigDecimal latitude,
        @DecimalMin("-180") @DecimalMax("180") @Digits(integer = 3, fraction = 7)
        BigDecimal longitude) {
}
