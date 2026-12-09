package com.stockdragon.libraries.stockquotes.util;

import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

@Component
public class UsTickerNormalizer {

    private static final String US_SUFFIX = ".US";
    private static final Pattern VALID_US_TICKER = Pattern.compile("^[A-Z0-9][A-Z0-9.\\-]{0,15}$");

    public Optional<String> normalize(String rawSymbol) {
        if (rawSymbol == null || rawSymbol.isBlank()) {
            return Optional.empty();
        }
        String normalized = rawSymbol.trim().toUpperCase(Locale.ROOT);
        if (normalized.endsWith(US_SUFFIX)) {
            normalized = normalized.substring(0, normalized.length() - US_SUFFIX.length());
        }
        if (normalized.isEmpty() || !VALID_US_TICKER.matcher(normalized).matches()) {
            return Optional.empty();
        }
        return Optional.of(normalized);
    }
}
