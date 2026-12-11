package com.merchantplatform.merchant.dto;

import java.time.Instant;

import com.merchantplatform.identity.enums.UserStatus;
import com.merchantplatform.merchant.enums.StaffStatus;

/**
 * Staff details returned by the single-member lookup. Merchant data is intentionally excluded.
 */
public record StaffDetailsResponse(
        boolean present,
        Long staffId,
        Long userId,
        String firstName,
        String lastName,
        String mobileNumber,
        String email,
        String profileImageUrl,
        String role,
        String status,
        String accountStatus,
        String nextStep,
        Instant addedAt) {

    public static StaffDetailsResponse notPresent() {
        return new StaffDetailsResponse(false, null, null, null, null, null, null, null, null, null, null, null, null);
    }

    public static StaffDetailsResponse from(StaffView view, String profileImageUrl) {
        String nextStep = null;
        if (view.status() == StaffStatus.PENDING) {
            nextStep = view.accountStatus() == UserStatus.PENDING
                    ? "ACCOUNT_REQUIRES_SUPPORT"
                    : "ACCEPT_INVITATION";
        }
        return new StaffDetailsResponse(true, view.staffId(), view.userId(), view.firstName(), view.lastName(),
                view.mobileNumber(), view.email(), profileImageUrl, view.role(), view.status().name(),
                view.accountStatus().name(), nextStep, view.addedAt());
    }
}
