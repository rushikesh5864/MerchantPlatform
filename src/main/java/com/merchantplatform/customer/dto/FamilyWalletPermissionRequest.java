package com.merchantplatform.customer.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record FamilyWalletPermissionRequest(
        @NotNull @Size(max = 100) List<@NotNull @Positive Long> walletAccountIds
) {}
