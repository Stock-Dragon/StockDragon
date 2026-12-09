package com.stockdragon.libraries.stockquotes.exception;

import java.time.Instant;

public class RateLimitExceededException extends StockQuotesException {

    private final Instant retryAt;

    public RateLimitExceededException(String message, Instant retryAt) {
        super(message);
        this.retryAt = retryAt;
    }

    public Instant getRetryAt() {
        return retryAt;
    }
}
