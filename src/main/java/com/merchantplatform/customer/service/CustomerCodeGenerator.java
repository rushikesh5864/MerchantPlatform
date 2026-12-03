package com.merchantplatform.customer.service;

import org.springframework.stereotype.Component;

import com.merchantplatform.common.util.ReadableCodes;

/**
 * Generates {@code customers.customer_code} values such as {@code CU7KQ2M9XA}: "CU" plus 8 characters
 * from a 31-character alphabet without look-alikes (no 0/O, 1/I/L). 31^8 ≈ 8.5 × 10^11 combinations.
 */
@Component
public class CustomerCodeGenerator {

    static final String PREFIX = "CU";
    private static final int RANDOM_LENGTH = 8;

    public String next() {
        return ReadableCodes.random(PREFIX, RANDOM_LENGTH);
    }
}
