package com.merchantplatform.common.util;

import java.security.SecureRandom;

/**
 * Random, human-readable codes (customer and merchant codes): a prefix plus characters from a
 * 31-character alphabet without look-alikes (no 0/O, 1/I/L).
 */
public final class ReadableCodes {

    private static final char[] ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();

    private ReadableCodes() {
    }

    public static String random(String prefix, int length) {
        StringBuilder code = new StringBuilder(prefix.length() + length).append(prefix);
        for (int i = 0; i < length; i++) {
            code.append(ALPHABET[RANDOM.nextInt(ALPHABET.length)]);
        }
        return code.toString();
    }
}
