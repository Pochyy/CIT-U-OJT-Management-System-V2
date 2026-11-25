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

class AuthRateLimiterTest {

    private static final String KEY = "login|127.0.0.1|coordinator@citu.edu";
    private static final Duration WINDOW = Duration.ofMinutes(15);

    @Test
    void blocksAfterLimitAndAllowsAfterWindow() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        AuthRateLimiter limiter = new AuthRateLimiter(clock);

        for (int i = 0; i < 5; i++) {
            limiter.record(KEY, WINDOW);
        }

        assertThatThrownBy(() -> limiter.check(KEY, 5, WINDOW))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode())
                        .isEqualTo("TOO_MANY_ATTEMPTS"));

        clock.advance(Duration.ofMinutes(16));
        assertThatCode(() -> limiter.check(KEY, 5, WINDOW)).doesNotThrowAnyException();
    }

    @Test
    void clearRemovesFailures() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        AuthRateLimiter limiter = new AuthRateLimiter(clock);

        limiter.record(KEY, WINDOW);
        limiter.clear(KEY);

        assertThatCode(() -> limiter.check(KEY, 1, WINDOW)).doesNotThrowAnyException();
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
