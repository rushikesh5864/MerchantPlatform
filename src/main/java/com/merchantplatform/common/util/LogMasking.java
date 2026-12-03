package com.merchantplatform.common.util;

/**
 * Masks personal identifiers before they reach a log line.
 */
public final class LogMasking {

    private static final String FULL_MASK = "****";
    private static final int VISIBLE_DIGITS = 4;

    private LogMasking() {
    }

    /**
     * Keeps only the last four characters of a mobile number, for example {@code ******3210}.
     * Values of four characters or fewer are fully masked.
     */
    public static String maskMobile(String mobile) {
        if (mobile == null) {
            return FULL_MASK;
        }
        String value = mobile.strip();
        if (value.length() <= VISIBLE_DIGITS) {
            return FULL_MASK;
        }
        int hidden = value.length() - VISIBLE_DIGITS;
        return "*".repeat(hidden) + value.substring(hidden);
    }
}
