package com.merchantplatform.common.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class LogMaskingTest {

    @Test
    void keepsOnlyLastFourDigits() {
        assertThat(LogMasking.maskMobile("9876543210")).isEqualTo("******3210");
    }

    @Test
    void masksShortAndMissingValuesCompletely() {
        assertThat(LogMasking.maskMobile(null)).isEqualTo("****");
        assertThat(LogMasking.maskMobile("1234")).isEqualTo("****");
    }

    @Test
    void stripsSurroundingWhitespace() {
        assertThat(LogMasking.maskMobile(" 9876543210 ")).isEqualTo("******3210");
    }
}
