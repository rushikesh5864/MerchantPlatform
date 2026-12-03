package com.merchantplatform.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;

class LoginAttemptLimiterTest {

    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-03T10:00:00Z"));
    private final LoginAttemptLimiter limiter = new LoginAttemptLimiter(new SecurityProperties(4,
            new SecurityProperties.Jwt("unused", Duration.ofMinutes(30), "test"),
            new SecurityProperties.Cors(List.of()),
            new SecurityProperties.Login(3, Duration.ofMinutes(15))), clock);

    @Test
    void blocksAfterMaxFailuresInsideWindow() {
        limiter.recordFailure("+919876543210");
        limiter.recordFailure("+919876543210");
        assertThat(limiter.isBlocked("+919876543210")).isFalse();

        limiter.recordFailure("+919876543210");

        assertThat(limiter.isBlocked("+919876543210")).isTrue();
        assertThat(limiter.isBlocked("+919999999999")).isFalse();
    }

    @Test
    void failuresExpireAfterWindow() {
        for (int i = 0; i < 3; i++) {
            limiter.recordFailure("+919876543210");
        }
        clock.advance(Duration.ofMinutes(16));

        assertThat(limiter.isBlocked("+919876543210")).isFalse();
    }

    @Test
    void successfulLoginResets() {
        for (int i = 0; i < 3; i++) {
            limiter.recordFailure("+919876543210");
        }

        limiter.reset("+919876543210");

        assertThat(limiter.isBlocked("+919876543210")).isFalse();
    }

    static final class MutableClock extends Clock {

        private Instant now;

        MutableClock(Instant start) {
            this.now = start;
        }

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
