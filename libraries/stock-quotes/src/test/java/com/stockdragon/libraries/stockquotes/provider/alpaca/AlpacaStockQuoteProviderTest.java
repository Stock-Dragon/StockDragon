package com.stockdragon.libraries.stockquotes.provider.alpaca;

import com.stockdragon.libraries.stockquotes.client.alpaca.AlpacaSnapshotsClient;
import com.stockdragon.libraries.stockquotes.client.alpaca.dto.AlpacaSnapshotDto;
import com.stockdragon.libraries.stockquotes.client.alpaca.dto.AlpacaTradeDto;
import com.stockdragon.libraries.stockquotes.config.AlpacaProperties;
import com.stockdragon.libraries.stockquotes.config.StockQuotesProperties;
import com.stockdragon.libraries.stockquotes.exception.InvalidSymbolsBatchException;
import com.stockdragon.libraries.stockquotes.exception.RateLimitExceededException;
import com.stockdragon.libraries.stockquotes.model.type.AlpacaFeed;
import com.stockdragon.libraries.stockquotes.resilience.SlidingWindowRateLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlpacaStockQuoteProviderTest {

    private static final Instant NOW = Instant.parse("2026-12-08T15:00:00Z");

    @Mock
    private AlpacaSnapshotsClient snapshotsClient;

    private SlidingWindowRateLimiter rateLimiter;
    private AlpacaStockQuoteProvider provider;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        rateLimiter = new SlidingWindowRateLimiter(new StockQuotesProperties(Duration.ofSeconds(30), 100), clock);
        AlpacaProperties alpacaProperties = new AlpacaProperties(
                "https://data.alpaca.markets",
                "key",
                "secret",
                AlpacaFeed.IEX,
                2,
                Duration.ofSeconds(5),
                Duration.ofSeconds(10)
        );
        provider = new AlpacaStockQuoteProvider(
                snapshotsClient,
                new AlpacaSnapshotMapper(),
                alpacaProperties,
                rateLimiter,
                clock
        );
    }

    @Test
    void chunksRequestsByConfiguredBatchSize() {
        when(snapshotsClient.fetchSnapshots(List.of("AAPL", "MSFT")))
                .thenReturn(Map.of("AAPL", snapshot("100.00"), "MSFT", snapshot("200.00")));
        when(snapshotsClient.fetchSnapshots(List.of("NVDA")))
                .thenReturn(Map.of("NVDA", snapshot("300.00")));

        var result = provider.fetchQuotes(List.of("AAPL", "MSFT", "NVDA"));

        assertThat(result).containsOnlyKeys("AAPL", "MSFT", "NVDA");
        assertThat(result.get("NVDA").price()).isEqualByComparingTo("300.00");
        verify(snapshotsClient).fetchSnapshots(List.of("AAPL", "MSFT"));
        verify(snapshotsClient).fetchSnapshots(List.of("NVDA"));
    }

    @Test
    void isolatesInvalidSymbolWhenBatchRejected() {
        when(snapshotsClient.fetchSnapshots(List.of("AAPL", "BAD")))
                .thenThrow(new InvalidSymbolsBatchException("bad symbol"));
        when(snapshotsClient.fetchSnapshots(List.of("AAPL")))
                .thenReturn(Map.of("AAPL", snapshot("100.00")));
        when(snapshotsClient.fetchSnapshots(List.of("BAD")))
                .thenThrow(new InvalidSymbolsBatchException("bad symbol"));

        var result = provider.fetchQuotes(List.of("AAPL", "BAD"));

        assertThat(result).containsOnlyKeys("AAPL");
        assertThat(result.get("AAPL").price()).isEqualByComparingTo("100.00");
    }

    @Test
    void appliesUpstreamCooldownOnRateLimitExceeded() {
        Instant retryAt = NOW.plusSeconds(30);
        when(snapshotsClient.fetchSnapshots(anyCollection()))
                .thenThrow(new RateLimitExceededException("429", retryAt));

        assertThatThrownBy(() -> provider.fetchQuotes(List.of("AAPL")))
                .isInstanceOf(RateLimitExceededException.class);
        assertThatThrownBy(() -> rateLimiter.acquire())
                .isInstanceOf(RateLimitExceededException.class);
    }

    private AlpacaSnapshotDto snapshot(String price) {
        return new AlpacaSnapshotDto(
                new AlpacaTradeDto(NOW, "V", new BigDecimal(price), 10L, List.of(), 1L, "C", null),
                null, null, null, null
        );
    }
}
