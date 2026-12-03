package com.merchantplatform.merchant.dto;

import com.merchantplatform.identity.dto.AuthTokenResponse;

/**
 * Result of a new merchant-owner registration: a signed-in session plus the (PENDING) merchant.
 */
public record MerchantRegistrationResponse(AuthTokenResponse session, MerchantResponse merchant) {
}
