package com.parkinggarage.security;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class RateLimiterTests {

    private Instant now = Instant.parse("2026-01-01T10:00:50Z");

    private final RateLimiter limiter = new RateLimiter(new Clock() {
        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }, 3, 2);

    @Test
    void refusesWhatIsOverTheLimitUntilTheNextMinute() {
        for (int i = 0; i < 3; i++) {
            limiter.countRequest("a");
        }
        assertThatThrownBy(() -> limiter.countRequest("a"))
                .isInstanceOfSatisfying(TooManyRequestsException.class,
                        e -> org.assertj.core.api.Assertions.assertThat(e.retryAfterSeconds()).isEqualTo(10));
        assertThatCode(() -> limiter.countRequest("b")).doesNotThrowAnyException();

        now = now.plusSeconds(10);
        assertThatCode(() -> limiter.countRequest("a")).doesNotThrowAnyException();
    }

    @Test
    void signInsAreCountedPerUserName() {
        limiter.countSignIn("admin");
        limiter.countSignIn("admin");
        assertThatThrownBy(() -> limiter.countSignIn("admin")).isInstanceOf(TooManyRequestsException.class);
        assertThatCode(() -> limiter.countSignIn("manager")).doesNotThrowAnyException();
    }

    @Test
    void aLateRequestFromTheLastMinuteDoesNotResetTheCounts() {
        now = now.plusSeconds(10);
        for (int i = 0; i < 3; i++) {
            limiter.countRequest("a");
        }
        now = now.minusSeconds(1);
        limiter.countRequest("late");
        now = now.plusSeconds(1);
        assertThatThrownBy(() -> limiter.countRequest("a")).isInstanceOf(TooManyRequestsException.class);
    }
}
