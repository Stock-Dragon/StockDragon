package com.stockdragon.libraries.stockquotes.service;

import com.stockdragon.libraries.stockquotes.api.LiveQuotesService;
import com.stockdragon.libraries.stockquotes.api.StockQuoteProvider;
import com.stockdragon.libraries.stockquotes.config.StockQuotesProperties;
import com.stockdragon.libraries.stockquotes.exception.QuoteNotFoundException;
import com.stockdragon.libraries.stockquotes.model.dto.StockQuote;
import com.stockdragon.libraries.stockquotes.util.UsTickerNormalizer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class LiveQuotesServiceImpl implements LiveQuotesService {

    private final StockQuoteProvider stockQuoteProvider;
    private final UsTickerNormalizer tickerNormalizer;
    private final StockQuotesProperties properties;
    private final Clock stockQuotesClock;

    private final ConcurrentHashMap<String, CachedQuote> cache = new ConcurrentHashMap<>();

    @Override
    public Optional<StockQuote> findQuote(String symbol) {
        if (symbol == null || symbol.isBlank()) {
            return Optional.empty();
        }
        String key = symbol.trim();
        return Optional.ofNullable(getQuotes(Set.of(key)).get(key));
    }

    @Override
    public StockQuote getQuote(String symbol) {
        return findQuote(symbol)
                .orElseThrow(() -> new QuoteNotFoundException(symbol == null ? "" : symbol.trim()));
    }

    @Override
    public Map<String, StockQuote> getQuotes(Collection<String> symbols) {
        if (symbols == null || symbols.isEmpty()) {
            return Map.of();
        }

        Map<String, String> requestedToNormalized = new LinkedHashMap<>();
        for (String raw : symbols) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            String trimmed = raw.trim();
            tickerNormalizer.normalize(trimmed)
                    .ifPresent(normalized -> requestedToNormalized.putIfAbsent(trimmed, normalized));
        }

        if (requestedToNormalized.isEmpty()) {
            return Map.of();
        }

        Instant now = stockQuotesClock.instant();
        Map<String, StockQuote> byNormalized = new LinkedHashMap<>();
        Set<String> misses = new LinkedHashSet<>();

        for (String normalized : requestedToNormalized.values()) {
            if (byNormalized.containsKey(normalized)) {
                continue;
            }
            CachedQuote cached = getValidCached(normalized, now);
            if (cached != null) {
                byNormalized.put(normalized, cached.quote());
            } else {
                misses.add(normalized);
            }
        }

        if (!misses.isEmpty()) {
            Map<String, StockQuote> fetched = stockQuoteProvider.fetchQuotes(misses);
            Instant expiresAt = computeExpiry(now);
            fetched.forEach((normalized, quote) -> {
                byNormalized.put(normalized, quote);
                if (expiresAt != null) {
                    cache.put(normalized, new CachedQuote(quote, expiresAt));
                }
            });
        }

        Map<String, StockQuote> result = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : requestedToNormalized.entrySet()) {
            StockQuote quote = byNormalized.get(entry.getValue());
            if (quote != null) {
                result.put(entry.getKey(), withRequestedSymbol(quote, entry.getKey()));
            }
        }
        return result;
    }

    private CachedQuote getValidCached(String normalizedSymbol, Instant now) {
        if (!isCacheEnabled()) {
            return null;
        }
        CachedQuote entry = cache.get(normalizedSymbol);
        if (entry == null) {
            return null;
        }
        if (!entry.expiresAt().isAfter(now)) {
            cache.remove(normalizedSymbol, entry);
            return null;
        }
        return entry;
    }

    private boolean isCacheEnabled() {
        Duration ttl = properties.cacheTtl();
        return ttl != null && !ttl.isZero() && !ttl.isNegative();
    }

    private Instant computeExpiry(Instant now) {
        return isCacheEnabled() ? now.plus(properties.cacheTtl()) : null;
    }

    private StockQuote withRequestedSymbol(StockQuote quote, String requestedSymbol) {
        if (requestedSymbol.equals(quote.symbol())) {
            return quote;
        }
        return new StockQuote(
                requestedSymbol,
                quote.providerSymbol(),
                quote.price(),
                quote.previousClose(),
                quote.change(),
                quote.changePercent(),
                quote.open(),
                quote.high(),
                quote.low(),
                quote.volume(),
                quote.bidPrice(),
                quote.askPrice(),
                quote.bidSize(),
                quote.askSize(),
                quote.currencyCode(),
                quote.quoteTimestamp(),
                quote.fetchedAt(),
                quote.feed(),
                quote.source()
        );
    }

    private record CachedQuote(StockQuote quote, Instant expiresAt) {}
}
