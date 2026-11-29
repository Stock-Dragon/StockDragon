package com.stockdragon.libraries.instrumentsprovider.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityIdentifiersTest {

    @ParameterizedTest
    @ValueSource(strings = {"US0378331005", "CA06849F1080", "KYG694511059", "JE00BS44BN30", "PLOPTTC00011"})
    void acceptsValidIsins(String isin) {
        assertThat(SecurityIdentifiers.isValidIsin(isin)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"US0378331006", "us0378331005", "US037833100", "-", ""})
    void rejectsInvalidIsins(String isin) {
        assertThat(SecurityIdentifiers.isValidIsin(isin)).isFalse();
    }

    @Test
    void rejectsNullIsin() {
        assertThat(SecurityIdentifiers.isValidIsin(null)).isFalse();
    }
}
