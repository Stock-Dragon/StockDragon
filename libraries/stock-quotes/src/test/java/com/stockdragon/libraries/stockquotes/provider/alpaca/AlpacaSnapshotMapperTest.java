package com.stockdragon.libraries.stockquotes.provider.alpaca;

import com.stockdragon.libraries.stockquotes.client.alpaca.dto.AlpacaBarDto;
import com.stockdragon.libraries.stockquotes.client.alpaca.dto.AlpacaQuoteDto;
import com.stockdragon.libraries.stockquotes.client.alpaca.dto.AlpacaSnapshotDto;
import com.stockdragon.libraries.stockquotes.client.alpaca.dto.AlpacaTradeDto;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AlpacaSnapshotMapperTest {

    private static final Instant FETCHED_AT = Instant.parse("2026-12-08T15:00:00Z");

    private final AlpacaSnapshotMapper mapper = new AlpacaSnapshotMapper();

    @Test
    void mapsFullSnapshotWithChangeCalculations() {
        Instant tradeTime = Instant.parse("2026-12-08T14:59:55Z");
        Instant quoteTime = Instant.parse("2026-12-08T14:59:56Z");
        AlpacaSnapshotDto snapshot = new AlpacaSnapshotDto(
                new AlpacaTradeDto(tradeTime, "V", new BigDecimal("110.00"), 10L, List.of(), 1L, "C", null),
                new AlpacaQuoteDto(quoteTime, "V", new BigDecimal("110.10"), 20L, "V", new BigDecimal("109.90"), 30L, List.of(), "C"),
                new AlpacaBarDto(Instant.parse("2026-12-08T14:59:00Z"), new BigDecimal("109.50"), new BigDecimal("110.20"),
                        new BigDecimal("109.40"), new BigDecimal("110.00"), 500L, 5L, new BigDecimal("109.80")),
                new AlpacaBarDto(Instant.parse("2026-12-08T05:00:00Z"), new BigDecimal("102.00"), new BigDecimal("111.00"),
                        new BigDecimal("101.00"), new BigDecimal("110.00"), 25000L, 300L, new BigDecimal("106.50")),
                new AlpacaBarDto(Instant.parse("2026-12-07T05:00:00Z"), new BigDecimal("99.00"), new BigDecimal("101.00"),
                        new BigDecimal("98.50"), new BigDecimal("100.00"), 20000L, 250L, new BigDecimal("99.80"))
        );

        var quote = mapper.map("AAPL", snapshot, "iex", FETCHED_AT).orElseThrow();

        assertThat(quote.symbol()).isEqualTo("AAPL");
        assertThat(quote.providerSymbol()).isEqualTo("AAPL");
        assertThat(quote.price()).isEqualByComparingTo("110.00");
        assertThat(quote.previousClose()).isEqualByComparingTo("100.00");
        assertThat(quote.change()).isEqualByComparingTo("10.00");
        assertThat(quote.changePercent()).isEqualByComparingTo("10.0000");
        assertThat(quote.open()).isEqualByComparingTo("102.00");
        assertThat(quote.high()).isEqualByComparingTo("111.00");
        assertThat(quote.low()).isEqualByComparingTo("101.00");
        assertThat(quote.volume()).isEqualTo(25000L);
        assertThat(quote.bidPrice()).isEqualByComparingTo("109.90");
        assertThat(quote.askPrice()).isEqualByComparingTo("110.10");
        assertThat(quote.bidSize()).isEqualTo(30L);
        assertThat(quote.askSize()).isEqualTo(20L);
        assertThat(quote.currencyCode()).isEqualTo("USD");
        assertThat(quote.quoteTimestamp()).isEqualTo(quoteTime);
        assertThat(quote.fetchedAt()).isEqualTo(FETCHED_AT);
        assertThat(quote.feed()).isEqualTo("iex");
        assertThat(quote.source()).isEqualTo("alpaca");
    }

    @Test
    void fallsBackToDailyBarPriceAndIgnoresZeroBidAsk() {
        Instant barTime = Instant.parse("2026-12-08T05:00:00Z");
        AlpacaSnapshotDto snapshot = new AlpacaSnapshotDto(
                null,
                new AlpacaQuoteDto(barTime, "V", BigDecimal.ZERO, 0L, "V", BigDecimal.ZERO, 0L, List.of(), "C"),
                null,
                new AlpacaBarDto(barTime, new BigDecimal("50.00"), new BigDecimal("52.00"),
                        new BigDecimal("49.00"), new BigDecimal("51.50"), 1000L, 10L, new BigDecimal("50.50")),
                null
        );

        var quote = mapper.map("MSFT", snapshot, "delayed_sip", FETCHED_AT).orElseThrow();

        assertThat(quote.price()).isEqualByComparingTo("51.50");
        assertThat(quote.previousClose()).isNull();
        assertThat(quote.change()).isNull();
        assertThat(quote.changePercent()).isNull();
        assertThat(quote.bidPrice()).isNull();
        assertThat(quote.askPrice()).isNull();
        assertThat(quote.bidSize()).isNull();
        assertThat(quote.askSize()).isNull();
    }

    @Test
    void returnsEmptyWhenNoPriceAvailable() {
        AlpacaSnapshotDto empty = new AlpacaSnapshotDto(null, null, null, null, null);
        assertThat(mapper.map("AAPL", empty, "iex", FETCHED_AT)).isEmpty();
    }
}
