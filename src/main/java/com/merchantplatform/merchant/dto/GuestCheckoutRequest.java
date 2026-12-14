package com.merchantplatform.merchant.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.merchantplatform.wallet.enums.WalletPaymentMethod;

public record GuestCheckoutRequest(
        @NotNull
        @DecimalMin(value = "0.01", message = "must be greater than zero")
        @Digits(integer = 15, fraction = 2, message = "must fit numeric(19,2)")
        BigDecimal amount,
        @NotNull WalletPaymentMethod paymentMethod,
        String description,
        @Size(max = 30) String customerMobileNumber) {
}
