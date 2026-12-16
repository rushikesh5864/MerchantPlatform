package com.merchantplatform.identity.dto;

import java.time.Instant;
import java.util.List;

import com.merchantplatform.merchant.dto.MerchantMembershipResponse;

/**
 * The caller's own profile. Never contains the password hash or any other user's data.
 *
 * @param roles               global roles (CUSTOMER, MERCHANT_USER, PLATFORM_ADMIN)
 * @param customerCode        present when the user has a customer profile
 * @param profileImageUrl    complete URL for the user's uploaded profile photo, or {@code null}
// * @param merchantMemberships ACTIVE and PENDING memberships as owner or staff, with the role at each merchant
 */
public record UserProfileResponse(
        Long id,
        String mobileNumber,
        String email,
        String firstName,
        String lastName,
        String profileImageUrl,
        String profilePhotoBase64,
        String profilePhotoContentType,
        String type,
        String status,
        List<String> roles,
        String customerCode,
        List<MerchantMembershipResponse> merchantMemberships,
        Instant lastLoginAt,
        Instant createdAt) {
}
