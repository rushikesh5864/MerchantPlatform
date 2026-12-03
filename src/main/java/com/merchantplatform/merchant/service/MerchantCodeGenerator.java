package com.merchantplatform.merchant.service;

import org.springframework.stereotype.Component;

import com.merchantplatform.common.util.ReadableCodes;

/**
 * Generates {@code merchants.merchant_code} values such as {@code MR4HT8KQ2W} ("MR" + 8 readable characters).
 * Customers use this code to find and join a merchant.
 */
@Component
public class MerchantCodeGenerator {

    static final String PREFIX = "MR";
    private static final int RANDOM_LENGTH = 8;

    public String next() {
        return ReadableCodes.random(PREFIX, RANDOM_LENGTH);
    }
}
