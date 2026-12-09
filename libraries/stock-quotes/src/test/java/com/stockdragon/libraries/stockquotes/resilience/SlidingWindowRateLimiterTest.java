package com.stockdragon.libraries.stockquotes.resilience;

import com.stockdragon.libraries.stockquotes.config.StockQuotesProperties;
import com.stockdragon.libraries.stockquotes.exception.RateLimitExceededException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SlidingWindowRateLimiterTest {

    @Test
    void enforcesPerMinuteLimitAndRecoversAfterWindow() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-08T15:00:00Z"));
        SlidingWindowRateLimiter limiter = new SlidingWindowRateLimiter(
                new StockQuotesProperties(Duration.ofSeconds(30), 2), clock);

        assertThatCode(limiter::acquire).doesNotThrowAnyException();
        clock.advance(Duration.ofSeconds(10));
        assertThatCode(limiter::acquire).doesNotThrowAnyException();

        assertThatThrownBy(limiter::acquire)
                .isInstanceOf(RateLimitExceededException.class);

        clock.advance(Duration.ofSeconds(50));
        assertThatCode(limiter::acquire).doesNotThrowAnyException();
    }

    @Test
    void respectsUpstreamCooldownBlock() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-08T15:00:00Z"));
        SlidingWindowRateLimiter limiter = new SlidingWindowRateLimiter(
                new StockQuotesProperties(Duration.ofSeconds(30), 10), clock);

        limiter.blockUntil(clock.instant().plusSeconds(45));

        assertThatThrownBy(limiter::acquire)
                .isInstanceOf(RateLimitExceededException.class);

        clock.advance(Duration.ofSeconds(45));
        assertThatCode(limiter::acquire).doesNotThrowAnyException();
    }

    private static final class MutableClock extends Clock {
        private Instant current;

        private MutableClock(Instant initial) {
            this.current = initial;
        }

        void advance(Duration duration) {
            current = current.plus(duration);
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
            return current;
        }
    }
}
