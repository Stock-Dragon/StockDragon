package com.stockdragon.libraries.stockquotes.model.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record StockQuote(
        String symbol,
        String providerSymbol,
        BigDecimal price,
        BigDecimal previousClose,
        BigDecimal change,
        BigDecimal changePercent,
        BigDecimal open,
        BigDecimal high,
        BigDecimal low,
        Long volume,
        BigDecimal bidPrice,
        BigDecimal askPrice,
        Long bidSize,
        Long askSize,
        String currencyCode,
        Instant quoteTimestamp,
        Instant fetchedAt,
        String feed,
        String source
) {}
