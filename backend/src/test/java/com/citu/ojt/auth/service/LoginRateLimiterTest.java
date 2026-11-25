package com.citu.ojt.auth.service;

import com.citu.ojt.common.error.ApiException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginRateLimiterTest {

    private static final String KEY = "127.0.0.1|coordinator@citu.edu";

    @Test
    void blocksAfterFiveFailuresAndAllowsAfterWindow() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        LoginRateLimiter limiter = new LoginRateLimiter(clock);

        for (int i = 0; i < 5; i++) {
            limiter.recordFailure(KEY);
        }

        assertThatThrownBy(() -> limiter.checkAllowed(KEY))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode())
                        .isEqualTo("TOO_MANY_ATTEMPTS"));

        clock.advance(Duration.ofMinutes(16));
        assertThatCode(() -> limiter.checkAllowed(KEY)).doesNotThrowAnyException();
    }

    @Test
    void successfulLoginClearsFailures() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        LoginRateLimiter limiter = new LoginRateLimiter(clock);

        limiter.recordFailure(KEY);
        limiter.clear(KEY);

        assertThatCode(() -> limiter.checkAllowed(KEY)).doesNotThrowAnyException();
    }

    private static final class MutableClock extends Clock {

        private Instant instant;

        private MutableClock(Instant instant) {
            this.instant = instant;
        }

        private void advance(Duration duration) {
            instant = instant.plus(duration);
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
            return instant;
        }
    }
}
