package com.merchantplatform.merchant.dto;

import java.time.Instant;

import com.merchantplatform.identity.enums.UserStatus;
import com.merchantplatform.merchant.enums.StaffStatus;

/**
 * A staff member of one merchant, as the owner or a manager sees it.
 *
 * @param staffId       {@code merchant_staff.id}
 * @param status        membership status at this merchant
 * @param accountStatus login account status (PENDING until the person activates their login)
 */
public record StaffView(
        Long staffId,
        Long userId,
        String firstName,
        String lastName,
        String mobileNumber,
        String email,
        String profileImagePath,
        String role,
        StaffStatus status,
        UserStatus accountStatus,
        Instant addedAt) {
}
