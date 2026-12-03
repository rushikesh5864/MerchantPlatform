package com.merchantplatform.merchant.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.merchantplatform.merchant.enums.MerchantStatus;

/**
 * Platform-admin decision on a merchant: ACTIVE (approve or reactivate), REJECTED or SUSPENDED.
 *
 * @param reason optional note, stored in the audit log
 */
public record MerchantStatusChangeRequest(
        @NotNull
        MerchantStatus status,
        @Size(max = 500)
        String reason) {
}
