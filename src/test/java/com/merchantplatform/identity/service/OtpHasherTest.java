package com.merchantplatform.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.Base64;

import org.junit.jupiter.api.Test;

import com.merchantplatform.identity.config.OtpProperties;
import com.merchantplatform.identity.enums.OtpPurpose;

class OtpHasherTest {

    private static final String PEPPER = Base64.getEncoder().encodeToString("unit-test-otp-pepper-0123456789abcdef".getBytes());
    private final OtpHasher hasher = new OtpHasher(properties(PEPPER));

    @Test
    void hashIsHexAndNeverTheCode() {
        String hash = hasher.hash(OtpPurpose.REGISTER, "+919876543210", "123456");

        assertThat(hash).hasSize(64).matches("[0-9a-f]+").doesNotContain("123456");
    }

    @Test
    void matchesOnlyTheSameCodeMobileAndPurpose() {
        String hash = hasher.hash(OtpPurpose.REGISTER, "+919876543210", "123456");

        assertThat(hasher.matches(OtpPurpose.REGISTER, "+919876543210", "123456", hash)).isTrue();
        assertThat(hasher.matches(OtpPurpose.REGISTER, "+919876543210", "123457", hash)).isFalse();
        assertThat(hasher.matches(OtpPurpose.REGISTER, "+919876543211", "123456", hash)).isFalse();
        assertThat(hasher.matches(OtpPurpose.RESET_PASSWORD, "+919876543210", "123456", hash)).isFalse();
    }

    @Test
    void shortPepperFailsFast() {
        String shortPepper = Base64.getEncoder().encodeToString(new byte[8]);

        assertThatThrownBy(() -> new OtpHasher(properties(shortPepper))).isInstanceOf(IllegalStateException.class);
    }

    private static OtpProperties properties(String pepper) {
        return new OtpProperties(6, Duration.ofMinutes(5), 5, 5, pepper, OtpProperties.Delivery.DEV_RESPONSE, null);
    }
}
