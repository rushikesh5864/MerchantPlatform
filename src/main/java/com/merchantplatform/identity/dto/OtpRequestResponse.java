package com.merchantplatform.identity.dto;

/**
 * @param expiresInSeconds validity of the OTP
 * @param devOtp           the code itself, only when OTP delivery is DEV_RESPONSE; otherwise {@code null}
 */
public record OtpRequestResponse(long expiresInSeconds, String devOtp) {
}
