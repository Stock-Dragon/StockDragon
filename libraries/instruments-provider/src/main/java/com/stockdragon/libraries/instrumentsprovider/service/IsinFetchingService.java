package com.stockdragon.libraries.instrumentsprovider.service;

import com.stockdragon.libraries.instrumentsprovider.util.SecurityIdentifiers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Optional;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class IsinFetchingService {

    private static final String INSTRUMENT_URI = "/pl/akcje/{slug}";

    private static final String ERROR_NO_PAGE = "No instrument page for {} (status {})";
    private static final String ERROR_CANT_FETCH_ISIN = "Error fetching the ISIN page for %s with status %d";

    private static final Pattern ISIN_IN_HTML = Pattern.compile("<p>ISIN</p>.*?<p>([^<]+)</p>", Pattern.DOTALL);

    private final RestClient xtbIsinsRestClient;

    public Optional<String> getIsin(String slug) {
        return fetchHtml(slug).flatMap(this::extractIsin);
    }

    private Optional<String> fetchHtml(String slug) {
        return xtbIsinsRestClient.get()
                .uri(INSTRUMENT_URI, slug)
                .exchange((request, response) -> {
                    int status = response.getStatusCode().value();
                    return switch (status) {
                        case 200 -> Optional.ofNullable(response.bodyTo(String.class));
                        case 403, 404 -> {
                            log.debug(ERROR_NO_PAGE, slug, status);
                            yield Optional.empty();
                        }
                        default -> throw new IllegalStateException(ERROR_CANT_FETCH_ISIN.formatted(slug, status));
                    };
                });
    }

    private Optional<String> extractIsin(String html) {
        var matcher = ISIN_IN_HTML.matcher(html);
        if (!matcher.find()) {
            return Optional.empty();
        }
        String isin = matcher.group(1).trim();
        return SecurityIdentifiers.isValidIsin(isin) ? Optional.of(isin) : Optional.empty();
    }
}
