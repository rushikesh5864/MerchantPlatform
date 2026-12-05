package com.merchantplatform.identity.enums;

/**
 * Values written to {@code identity_otp_verifications.purpose}. An OTP issued for one purpose can
 * never be used for another (the purpose is part of the stored HMAC).
 * <ul>
 *   <li>REGISTER – new customer or merchant-owner account</li>
 *   <li>RESET_PASSWORD – forgotten password</li>
 * </ul>
 * WALLET_PAYMENT is added in Phase 7.
 */
public enum OtpPurpose {
    REGISTER,
    RESET_PASSWORD
}
