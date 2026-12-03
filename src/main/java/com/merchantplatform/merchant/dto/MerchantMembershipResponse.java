package com.merchantplatform.merchant.dto;

/**
 * A merchant the caller belongs to, returned in login and profile responses so the client can open the
 * right portal (owner, manager or cashier) and merchant.
 */
public record MerchantMembershipResponse(
        Long membershipId,
        Long merchantId,
        String merchantCode,
        String businessName,
        String merchantStatus,
        String role,
        String status) {

    public static MerchantMembershipResponse from(MerchantMembershipView view) {
        return new MerchantMembershipResponse(view.membershipId(), view.merchantId(), view.merchantCode(),
                view.businessName(), view.merchantStatus().name(), view.role(), view.status().name());
    }
}
