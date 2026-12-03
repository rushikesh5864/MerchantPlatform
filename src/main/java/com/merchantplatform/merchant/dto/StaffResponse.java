package com.merchantplatform.merchant.dto;

import java.time.Instant;

/**
 * A staff member as the owner sees it.
 *
 * @param status        membership at this merchant: PENDING, ACTIVE, INACTIVE or DECLINED
 * @param accountStatus login account: PENDING until the person activates it with an OTP
 * @param nextStep      what has to happen before the person can work, or {@code null} when nothing
 */
public record StaffResponse(
        Long staffId,
        Long userId,
        String firstName,
        String lastName,
        String mobileNumber,
        String email,
        String role,
        String status,
        String accountStatus,
        String nextStep,
        Instant addedAt) {

    public static StaffResponse from(StaffView view) {
        String nextStep = null;
        if (view.status() == com.merchantplatform.merchant.enums.StaffStatus.PENDING) {
            nextStep = view.accountStatus() == com.merchantplatform.identity.enums.UserStatus.PENDING
                    ? "ACTIVATE_ACCOUNT_WITH_OTP"
                    : "ACCEPT_INVITATION";
        }
        return new StaffResponse(view.staffId(), view.userId(), view.firstName(), view.lastName(), view.mobileNumber(),
                view.email(), view.role(), view.status().name(), view.accountStatus().name(), nextStep, view.addedAt());
    }
}
