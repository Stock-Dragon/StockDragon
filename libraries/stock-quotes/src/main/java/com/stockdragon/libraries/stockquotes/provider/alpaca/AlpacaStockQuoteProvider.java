package com.stockdragon.libraries.stockquotes.provider.alpaca;

import com.stockdragon.libraries.stockquotes.api.StockQuoteProvider;
import com.stockdragon.libraries.stockquotes.client.alpaca.AlpacaSnapshotsClient;
import com.stockdragon.libraries.stockquotes.client.alpaca.dto.AlpacaSnapshotDto;
import com.stockdragon.libraries.stockquotes.config.AlpacaProperties;
import com.stockdragon.libraries.stockquotes.exception.InvalidSymbolsBatchException;
import com.stockdragon.libraries.stockquotes.exception.RateLimitExceededException;
import com.stockdragon.libraries.stockquotes.model.dto.StockQuote;
import com.stockdragon.libraries.stockquotes.resilience.SlidingWindowRateLimiter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class AlpacaStockQuoteProvider implements StockQuoteProvider {

    private static final String PROVIDER_NAME = "alpaca";

    private final AlpacaSnapshotsClient snapshotsClient;
    private final AlpacaSnapshotMapper snapshotMapper;
    private final AlpacaProperties alpacaProperties;
    private final SlidingWindowRateLimiter rateLimiter;
    private final Clock stockQuotesClock;

    @Override
    public String getProviderName() {
        return PROVIDER_NAME;
    }

    @Override
    public Map<String, StockQuote> fetchQuotes(Collection<String> normalizedSymbols) {
        if (normalizedSymbols == null || normalizedSymbols.isEmpty()) {
            return Map.of();
        }
        List<String> uniqueSymbols = normalizedSymbols.stream().distinct().toList();
        int batchSize = alpacaProperties.batchSize();

        Map<String, StockQuote> result = new LinkedHashMap<>();
        for (int from = 0; from < uniqueSymbols.size(); from += batchSize) {
            List<String> batch = uniqueSymbols.subList(from, Math.min(from + batchSize, uniqueSymbols.size()));
            result.putAll(fetchBatchSafely(batch));
        }
        return result;
    }

    private Map<String, StockQuote> fetchBatchSafely(List<String> batch) {
        try {
            return executeBatch(batch);
        } catch (InvalidSymbolsBatchException e) {
            if (batch.size() == 1) {
                log.warn("Skipping invalid or unsupported Alpaca symbol: {}", batch.getFirst());
                return Map.of();
            }
            log.warn("Batch rejected by Alpaca ({}), splitting {} symbols to isolate invalid tickers",
                    e.getMessage(), batch.size());
            int mid = batch.size() / 2;
            Map<String, StockQuote> combined = new LinkedHashMap<>();
            combined.putAll(fetchBatchSafely(new ArrayList<>(batch.subList(0, mid))));
            combined.putAll(fetchBatchSafely(new ArrayList<>(batch.subList(mid, batch.size()))));
            return combined;
        }
    }

    private Map<String, StockQuote> executeBatch(List<String> batch) {
        rateLimiter.acquire();
        Map<String, AlpacaSnapshotDto> rawSnapshots;
        try {
            rawSnapshots = snapshotsClient.fetchSnapshots(batch);
        } catch (RateLimitExceededException e) {
            rateLimiter.blockUntil(e.getRetryAt());
            throw e;
        }
        Instant fetchedAt = stockQuotesClock.instant();
        String feed = alpacaProperties.feed().apiValue();

        Map<String, StockQuote> quotes = new LinkedHashMap<>();
        for (Map.Entry<String, AlpacaSnapshotDto> entry : rawSnapshots.entrySet()) {
            snapshotMapper.map(entry.getKey(), entry.getValue(), feed, fetchedAt)
                    .ifPresent(quote -> quotes.put(entry.getKey(), quote));
        }
        return quotes;
    }
}
