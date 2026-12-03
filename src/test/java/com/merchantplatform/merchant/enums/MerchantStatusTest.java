package com.merchantplatform.merchant.enums;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MerchantStatusTest {

    @ParameterizedTest
    @CsvSource({
            "PENDING,   ACTIVE,    true",
            "PENDING,   REJECTED,  true",
            "PENDING,   SUSPENDED, false",
            "ACTIVE,    SUSPENDED, true",
            "ACTIVE,    ACTIVE,    false",
            "ACTIVE,    PENDING,   false",
            "SUSPENDED, ACTIVE,    true",
            "SUSPENDED, REJECTED,  false",
            "REJECTED,  ACTIVE,    false",
            "REJECTED,  PENDING,   false"
    })
    void allowedTransitions(MerchantStatus from, MerchantStatus to, boolean allowed) {
        assertThat(from.canMoveTo(to)).isEqualTo(allowed);
    }
}
