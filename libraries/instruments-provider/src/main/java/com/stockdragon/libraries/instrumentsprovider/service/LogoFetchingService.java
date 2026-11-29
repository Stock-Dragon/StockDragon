package com.stockdragon.libraries.instrumentsprovider.service;

import com.stockdragon.libraries.instrumentsprovider.exception.LogoConversionException;
import com.stockdragon.libraries.instrumentsprovider.model.dto.FetchedLogos;
import com.stockdragon.libraries.instrumentsprovider.util.SvgToPngConverter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Locale;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class LogoFetchingService {

    private static final String LOGOS_URI = "/{name}.svg";

    private static final String ERROR_CANT_FETCH_LOGO = "Error fetching the logo for %s with status %s";
    private static final String ERROR_NO_LOGO_FOUND = "No logo for {} (status {})";
    private static final String ERROR_PNG_CONVERSION = "Cannot convert the logo of {} to PNG: {}";

    private final RestClient xtbLogosRestClient;
    private final SvgToPngConverter converter;

    public Optional<FetchedLogos> getLogos(String symbol) {
        return fetchSvg(symbol).map(svg -> toFetchedLogos(symbol, svg));
    }

    private Optional<byte[]> fetchSvg(String symbol) {
        return xtbLogosRestClient.get()
                .uri(LOGOS_URI, buildLogoName(symbol))
                .exchange((request, response) -> {
                    int status = response.getStatusCode().value();
                    return switch (status) {
                        case 200 -> Optional.ofNullable(response.bodyTo(byte[].class));
                        case 403, 404 -> {
                            log.debug(ERROR_NO_LOGO_FOUND, symbol, status);
                            yield Optional.empty();
                        }
                        default -> throw new IllegalStateException(
                                ERROR_CANT_FETCH_LOGO.formatted(symbol, status)
                        );
                    };
                });
    }

    private String buildLogoName(String symbol) {
        int dot = symbol.indexOf(".");
        String s = dot >= 0 ? symbol.substring(0, dot) + "_" + symbol.substring(dot + 1) : symbol;
        return s.toLowerCase(Locale.ROOT);
    }

    private FetchedLogos toFetchedLogos(String symbol, byte[] svg) {
        return FetchedLogos.builder()
                .logoSvg(svg)
                .logoPng(convertToPng(symbol, svg))
                .build();
    }

    private byte[] convertToPng(String symbol, byte[] svg) {
        try {
            return converter.convertSvgToPng(svg);
        } catch (LogoConversionException | IllegalArgumentException e) {
            log.warn(ERROR_PNG_CONVERSION, symbol, e.getMessage());
            return null;
        }
    }

}
