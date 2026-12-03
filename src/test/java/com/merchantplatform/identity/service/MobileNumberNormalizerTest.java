package com.merchantplatform.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.merchantplatform.common.exception.BusinessValidationException;
import com.merchantplatform.identity.config.PhoneProperties;

class MobileNumberNormalizerTest {

    private final MobileNumberNormalizer normalizer = new MobileNumberNormalizer(new PhoneProperties("+91"));

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "9876543210        | +919876543210",
            "98765 43210       | +919876543210",
            "09876543210       | +919876543210",
            "+91 98765-43210   | +919876543210",
            "0091 9876543210   | +919876543210",
            "+1 (415) 555-0100 | +14155550100"
    })
    void normalisesToE164(String input, String expected) {
        assertThat(normalizer.normalize(input)).isEqualTo(expected);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"12345", "919876543210", "abc", "+12", "+1234567890123456"})
    void rejectsInvalidNumbers(String input) {
        assertThatThrownBy(() -> normalizer.normalize(input)).isInstanceOf(BusinessValidationException.class);
    }
}
