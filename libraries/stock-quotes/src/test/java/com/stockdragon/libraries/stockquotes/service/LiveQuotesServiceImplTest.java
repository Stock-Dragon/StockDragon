package com.stockdragon.libraries.stockquotes.service;

import com.stockdragon.libraries.stockquotes.api.StockQuoteProvider;
import com.stockdragon.libraries.stockquotes.config.StockQuotesProperties;
import com.stockdragon.libraries.stockquotes.exception.QuoteNotFoundException;
import com.stockdragon.libraries.stockquotes.model.dto.StockQuote;
import com.stockdragon.libraries.stockquotes.util.UsTickerNormalizer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LiveQuotesServiceImplTest {

    @Mock
    private StockQuoteProvider provider;

    private MutableClock clock;
    private LiveQuotesServiceImpl service;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(Instant.parse("2026-12-08T15:00:00Z"));
        service = new LiveQuotesServiceImpl(
                provider,
                new UsTickerNormalizer(),
                new StockQuotesProperties(Duration.ofSeconds(30), 180),
                clock
        );
    }

    @Test
    void normalizesSymbolsMapsBackToRequestedKeysAndDeduplicatesProviderCalls() {
        when(provider.fetchQuotes(Set.of("AAPL", "MSFT"))).thenReturn(Map.of(
                "AAPL", quote("AAPL", "242.50"),
                "MSFT", quote("MSFT", "420.10")
        ));

        var result = service.getQuotes(List.of("AAPL.US", "aapl.us", "MSFT"));

        assertThat(result).containsOnlyKeys("AAPL.US", "aapl.us", "MSFT");
        assertThat(result.get("AAPL.US").symbol()).isEqualTo("AAPL.US");
        assertThat(result.get("AAPL.US").providerSymbol()).isEqualTo("AAPL");
        assertThat(result.get("AAPL.US").price()).isEqualByComparingTo("242.50");
        assertThat(result.get("aapl.us").symbol()).isEqualTo("aapl.us");
        assertThat(result.get("MSFT").price()).isEqualByComparingTo("420.10");
        verify(provider, times(1)).fetchQuotes(Set.of("AAPL", "MSFT"));
    }

    @Test
    void cachesWithinTtlAndFetchesOnlyMissesThenRefreshesAfterExpiry() {
        when(provider.fetchQuotes(Set.of("AAPL")))
                .thenReturn(Map.of("AAPL", quote("AAPL", "242.50")))
                .thenReturn(Map.of("AAPL", quote("AAPL", "243.00")));
        when(provider.fetchQuotes(Set.of("NVDA")))
                .thenReturn(Map.of("NVDA", quote("NVDA", "140.00")));

        var first = service.getQuote("AAPL.US");
        assertThat(first.price()).isEqualByComparingTo("242.50");

        clock.advance(Duration.ofSeconds(10));
        var second = service.getQuotes(List.of("AAPL.US", "NVDA.US"));
        assertThat(second.get("AAPL.US").price()).isEqualByComparingTo("242.50");
        assertThat(second.get("NVDA.US").price()).isEqualByComparingTo("140.00");
        verify(provider, times(1)).fetchQuotes(Set.of("AAPL"));
        verify(provider, times(1)).fetchQuotes(Set.of("NVDA"));

        clock.advance(Duration.ofSeconds(25));
        var refreshed = service.getQuote("AAPL.US");
        assertThat(refreshed.price()).isEqualByComparingTo("243.00");
        verify(provider, times(2)).fetchQuotes(Set.of("AAPL"));
    }

    @Test
    void handlesMissingAndInvalidSymbolsGracefully() {
        assertThat(service.findQuote("   ")).isEmpty();
        assertThat(service.getQuotes(List.of("INVALID SYMBOL!"))).isEmpty();
        verifyNoInteractions(provider);

        when(provider.fetchQuotes(anyCollection())).thenReturn(Map.of());
        assertThat(service.findQuote("UNKNOWN")).isEmpty();
        assertThatThrownBy(() -> service.getQuote("UNKNOWN"))
                .isInstanceOf(QuoteNotFoundException.class);
    }

    private StockQuote quote(String symbol, String price) {
        return new StockQuote(
                symbol,
                symbol,
                new BigDecimal(price),
                new BigDecimal("240.00"),
                new BigDecimal("2.50"),
                new BigDecimal("1.0417"),
                new BigDecimal("241.00"),
                new BigDecimal("243.00"),
                new BigDecimal("240.50"),
                10000L,
                new BigDecimal("242.45"),
                new BigDecimal("242.55"),
                100L,
                100L,
                "USD",
                clock.instant(),
                clock.instant(),
                "iex",
                "alpaca"
        );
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
