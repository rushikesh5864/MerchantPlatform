package com.merchantplatform.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CheckoutPinValidationRequest(
        @NotBlank @Pattern(regexp = ValidationPatterns.PIN, message = ValidationPatterns.PIN_MESSAGE)
        String checkoutPin) {

    @Override
    public String toString() {
        return "CheckoutPinValidationRequest[redacted]";
    }
}
