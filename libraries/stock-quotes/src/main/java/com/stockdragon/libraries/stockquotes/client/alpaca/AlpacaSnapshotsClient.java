package com.stockdragon.libraries.stockquotes.client.alpaca;

import com.stockdragon.libraries.stockquotes.client.alpaca.dto.AlpacaSnapshotDto;
import com.stockdragon.libraries.stockquotes.config.AlpacaProperties;
import com.stockdragon.libraries.stockquotes.exception.InvalidSymbolsBatchException;
import com.stockdragon.libraries.stockquotes.exception.ProviderAuthenticationException;
import com.stockdragon.libraries.stockquotes.exception.ProviderUnavailableException;
import com.stockdragon.libraries.stockquotes.exception.RateLimitExceededException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class AlpacaSnapshotsClient {

    private static final String SNAPSHOTS_PATH = "/v2/stocks/snapshots";
    private static final String PARAM_SYMBOLS = "symbols";
    private static final String PARAM_FEED = "feed";
    private static final String HEADER_RATE_LIMIT_RESET = "X-RateLimit-Reset";
    private static final long DEFAULT_RATE_LIMIT_COOLDOWN_SECONDS = 60L;

    private static final ParameterizedTypeReference<Map<String, AlpacaSnapshotDto>> SNAPSHOTS_MAP_TYPE =
            new ParameterizedTypeReference<>() {};

    private final RestClient alpacaRestClient;
    private final AlpacaProperties alpacaProperties;
    private final Clock stockQuotesClock;

    public Map<String, AlpacaSnapshotDto> fetchSnapshots(Collection<String> symbols) {
        if (symbols == null || symbols.isEmpty()) {
            return Map.of();
        }
        String joinedSymbols = String.join(",", symbols);
        try {
            return alpacaRestClient.get()
                    .uri(builder -> builder
                            .path(SNAPSHOTS_PATH)
                            .queryParam(PARAM_SYMBOLS, joinedSymbols)
                            .queryParam(PARAM_FEED, alpacaProperties.feed().apiValue())
                            .build())
                    .exchange((request, response) -> {
                        int status = response.getStatusCode().value();
                        return switch (status) {
                            case 200 -> filterNonNullValues(response.bodyTo(SNAPSHOTS_MAP_TYPE));
                            case 400, 422 -> throw new InvalidSymbolsBatchException(
                                    "Alpaca rejected symbols batch (%d): %s".formatted(status, joinedSymbols));
                            case 401, 403 -> throw new ProviderAuthenticationException(
                                    "Alpaca authentication or feed authorization failed (%d) for feed '%s'"
                                            .formatted(status, alpacaProperties.feed().apiValue()));
                            case 429 -> throw new RateLimitExceededException(
                                    "Alpaca rate limit exceeded (429)",
                                    parseRetryAt(response.getHeaders().getFirst(HEADER_RATE_LIMIT_RESET)));
                            default -> throw new ProviderUnavailableException(
                                    "Alpaca Market Data API returned unexpected status: " + status);
                        };
                    });
        } catch (RestClientException e) {
            throw new ProviderUnavailableException("Failed to reach Alpaca Market Data API", e);
        }
    }

    private Map<String, AlpacaSnapshotDto> filterNonNullValues(Map<String, AlpacaSnapshotDto> raw) {
        if (raw == null || raw.isEmpty()) {
            return Map.of();
        }
        Map<String, AlpacaSnapshotDto> filtered = new LinkedHashMap<>();
        for (Map.Entry<String, AlpacaSnapshotDto> entry : raw.entrySet()) {
            if (entry.getValue() != null) {
                filtered.put(entry.getKey(), entry.getValue());
            }
        }
        return filtered;
    }

    private Instant parseRetryAt(String headerValue) {
        Instant fallback = stockQuotesClock.instant().plusSeconds(DEFAULT_RATE_LIMIT_COOLDOWN_SECONDS);
        if (headerValue == null || headerValue.isBlank()) {
            return fallback;
        }
        try {
            long epochSeconds = Long.parseLong(headerValue.trim());
            Instant parsed = Instant.ofEpochSecond(epochSeconds);
            return parsed.isAfter(stockQuotesClock.instant()) ? parsed : fallback;
        } catch (NumberFormatException e) {
            log.debug("Invalid {} header value: {}", HEADER_RATE_LIMIT_RESET, headerValue);
            return fallback;
        }
    }
}
