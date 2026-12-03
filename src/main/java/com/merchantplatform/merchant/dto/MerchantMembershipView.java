package com.merchantplatform.merchant.dto;

import com.merchantplatform.merchant.enums.MerchantStatus;
import com.merchantplatform.merchant.enums.StaffStatus;

/**
 * One of the caller's merchant memberships (owner or staff), as shown in the profile and login response.
 *
 * @param membershipId {@code merchant_staff.id}
 * @param role         MERCHANT_OWNER, MERCHANT_MANAGER or MERCHANT_CASHIER
 * @param status       membership status; only ACTIVE memberships can act for the merchant
 */
public record MerchantMembershipView(
        Long membershipId,
        Long merchantId,
        String merchantCode,
        String businessName,
        MerchantStatus merchantStatus,
        String role,
        StaffStatus status) {
}
