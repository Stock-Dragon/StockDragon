package com.stockdragon.libraries.stockquotes.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UsTickerNormalizerTest {

    private final UsTickerNormalizer normalizer = new UsTickerNormalizer();

    @Test
    void stripsUsSuffixAndUppercases() {
        assertThat(normalizer.normalize("aapl.us")).contains("AAPL");
        assertThat(normalizer.normalize(" MSFT.US ")).contains("MSFT");
        assertThat(normalizer.normalize("NVDA")).contains("NVDA");
        assertThat(normalizer.normalize("brk.b.us")).contains("BRK.B");
        assertThat(normalizer.normalize("BRK-B")).contains("BRK-B");
    }

    @Test
    void rejectsBlankOrMalformedSymbols() {
        assertThat(normalizer.normalize(null)).isEmpty();
        assertThat(normalizer.normalize("   ")).isEmpty();
        assertThat(normalizer.normalize(".US")).isEmpty();
        assertThat(normalizer.normalize("AAPL MSFT")).isEmpty();
        assertThat(normalizer.normalize("AAPL?foo=bar")).isEmpty();
    }
}
