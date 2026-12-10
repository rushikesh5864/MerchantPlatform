package com.merchantplatform.merchant.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import com.merchantplatform.wallet.enums.WalletPaymentMethod;

public record CustomerWalletTopUpRequest(
        @NotNull
        @DecimalMin(value = "0.01", message = "must be greater than zero")
        @Digits(integer = 15, fraction = 2, message = "must fit numeric(19,2)")
        BigDecimal amount,
        @DecimalMin(value = "0.00", message = "must not be negative")
        @Digits(integer = 15, fraction = 2, message = "must fit numeric(19,2)")
        BigDecimal promotionalBonus,
        @NotNull WalletPaymentMethod paymentMethod) {
}
