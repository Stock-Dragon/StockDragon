package com.stockdragon.libraries.stockquotes.provider.alpaca;

import com.stockdragon.libraries.stockquotes.client.alpaca.dto.AlpacaBarDto;
import com.stockdragon.libraries.stockquotes.client.alpaca.dto.AlpacaQuoteDto;
import com.stockdragon.libraries.stockquotes.client.alpaca.dto.AlpacaSnapshotDto;
import com.stockdragon.libraries.stockquotes.client.alpaca.dto.AlpacaTradeDto;
import com.stockdragon.libraries.stockquotes.model.dto.StockQuote;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

@Component
public class AlpacaSnapshotMapper {

    private static final String SOURCE_NAME = "alpaca";
    private static final String DEFAULT_CURRENCY = "USD";
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final int PERCENT_SCALE = 4;

    public Optional<StockQuote> map(String symbol, AlpacaSnapshotDto snapshot, String feed, Instant fetchedAt) {
        if (snapshot == null) {
            return Optional.empty();
        }
        BigDecimal price = resolvePrice(snapshot);
        if (price == null) {
            return Optional.empty();
        }

        AlpacaBarDto dailyBar = snapshot.dailyBar();
        AlpacaBarDto prevDailyBar = snapshot.prevDailyBar();
        AlpacaQuoteDto latestQuote = snapshot.latestQuote();

        BigDecimal previousClose = prevDailyBar == null ? null : prevDailyBar.c();
        BigDecimal change = previousClose == null ? null : price.subtract(previousClose);
        BigDecimal changePercent = computeChangePercent(change, previousClose);

        BigDecimal bidPrice = latestQuote == null ? null : positiveOrNull(latestQuote.bp());
        BigDecimal askPrice = latestQuote == null ? null : positiveOrNull(latestQuote.ap());

        return Optional.of(new StockQuote(
                symbol,
                symbol,
                price,
                previousClose,
                change,
                changePercent,
                dailyBar == null ? null : dailyBar.o(),
                dailyBar == null ? null : dailyBar.h(),
                dailyBar == null ? null : dailyBar.l(),
                dailyBar == null ? null : dailyBar.v(),
                bidPrice,
                askPrice,
                bidPrice == null ? null : latestQuote.bs(),
                askPrice == null ? null : latestQuote.as(),
                DEFAULT_CURRENCY,
                resolveTimestamp(snapshot),
                fetchedAt,
                feed,
                SOURCE_NAME
        ));
    }

    private BigDecimal resolvePrice(AlpacaSnapshotDto snapshot) {
        AlpacaTradeDto trade = snapshot.latestTrade();
        if (trade != null && trade.p() != null) {
            return trade.p();
        }
        if (snapshot.minuteBar() != null && snapshot.minuteBar().c() != null) {
            return snapshot.minuteBar().c();
        }
        if (snapshot.dailyBar() != null && snapshot.dailyBar().c() != null) {
            return snapshot.dailyBar().c();
        }
        if (snapshot.prevDailyBar() != null && snapshot.prevDailyBar().c() != null) {
            return snapshot.prevDailyBar().c();
        }
        return null;
    }

    private Instant resolveTimestamp(AlpacaSnapshotDto snapshot) {
        return Stream.of(
                        snapshot.latestTrade() == null ? null : snapshot.latestTrade().t(),
                        snapshot.latestQuote() == null ? null : snapshot.latestQuote().t(),
                        snapshot.minuteBar() == null ? null : snapshot.minuteBar().t(),
                        snapshot.dailyBar() == null ? null : snapshot.dailyBar().t(),
                        snapshot.prevDailyBar() == null ? null : snapshot.prevDailyBar().t()
                )
                .filter(Objects::nonNull)
                .max(Instant::compareTo)
                .orElse(null);
    }

    private BigDecimal computeChangePercent(BigDecimal change, BigDecimal previousClose) {
        if (change == null || previousClose == null || previousClose.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }
        return change.multiply(HUNDRED).divide(previousClose, PERCENT_SCALE, RoundingMode.HALF_UP);
    }

    private BigDecimal positiveOrNull(BigDecimal value) {
        return value == null || value.compareTo(BigDecimal.ZERO) <= 0 ? null : value;
    }
}
