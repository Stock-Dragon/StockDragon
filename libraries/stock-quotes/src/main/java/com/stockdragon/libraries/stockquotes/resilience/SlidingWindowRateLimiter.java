package com.stockdragon.libraries.stockquotes.resilience;

import com.stockdragon.libraries.stockquotes.config.StockQuotesProperties;
import com.stockdragon.libraries.stockquotes.exception.RateLimitExceededException;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;

@Component
public class SlidingWindowRateLimiter {

    private static final Duration WINDOW = Duration.ofMinutes(1);

    private final int maxRequestsPerMinute;
    private final Clock clock;
    private final Deque<Instant> timestamps = new ArrayDeque<>();
    private Instant blockedUntil = Instant.MIN;

    public SlidingWindowRateLimiter(StockQuotesProperties properties, Clock stockQuotesClock) {
        this.maxRequestsPerMinute = properties.rateLimitPerMinute();
        this.clock = stockQuotesClock;
    }

    public synchronized void acquire() {
        Instant now = clock.instant();
        if (now.isBefore(blockedUntil)) {
            throw new RateLimitExceededException("Rate limit cooldown active until " + blockedUntil, blockedUntil);
        }

        Instant cutoff = now.minus(WINDOW);
        while (!timestamps.isEmpty() && !timestamps.peekFirst().isAfter(cutoff)) {
            timestamps.removeFirst();
        }

        if (timestamps.size() >= maxRequestsPerMinute) {
            Instant retryAt = timestamps.peekFirst().plus(WINDOW);
            throw new RateLimitExceededException(
                    "Client-side rate limit (%d req/min) reached".formatted(maxRequestsPerMinute),
                    retryAt);
        }

        timestamps.addLast(now);
    }

    public synchronized void blockUntil(Instant retryAt) {
        if (retryAt != null && retryAt.isAfter(blockedUntil)) {
            blockedUntil = retryAt;
        }
    }
}
