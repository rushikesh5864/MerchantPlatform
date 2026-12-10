package com.merchantplatform.customer.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

public record CustomerWalletTransferRequest(
        @NotNull
        @DecimalMin(value = "0.0000", inclusive = false, message = "must be greater than zero")
        @Digits(integer = 15, fraction = 4, message = "must fit numeric(19,4)")
        BigDecimal amount,
        @NotBlank
        @Pattern(regexp = "[A-Z]{3}", message = "must be a three-letter uppercase currency code")
        String currency,
        @Positive Long walletAccountId,
        @Positive Long staffId) {
}
