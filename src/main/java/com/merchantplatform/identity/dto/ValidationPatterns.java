package com.merchantplatform.identity.dto;

/**
 * Shared Bean Validation patterns for identity requests.
 */
public final class ValidationPatterns {

    /** 8–64 characters with at least one letter and one digit (BCrypt reads at most 72 bytes). */
    public static final String PASSWORD = "^(?=.*[A-Za-z])(?=.*\\d).{8,64}$";
    public static final String PASSWORD_MESSAGE = "must be 8-64 characters and contain at least one letter and one digit";

    /** Digits only; length comes from configuration (default 6). */
    public static final String OTP = "^\\d{4,8}$";

    /** Raw input before normalisation: digits, spaces, +, -, dots and brackets. */
    public static final String MOBILE_INPUT = "^[0-9+\\-.()\\s]{8,25}$";

    public static final String PINCODE = "^[0-9A-Za-z\\- ]{3,10}$";

    public static final String PIN = "^\\d{4}$";

    public static final String PIN_MESSAGE = "must contain exactly 4 digits";

    private ValidationPatterns() {
    }
}
