package com.stockdragon.libraries.instrumentsprovider.service;

import com.stockdragon.libraries.instrumentsprovider.config.XtbProperties;
import com.stockdragon.libraries.instrumentsprovider.model.dto.FetchedInstrument;
import com.stockdragon.libraries.instrumentsprovider.model.dto.FetchedLogos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static com.stockdragon.libraries.instrumentsprovider.InstrumentFixtures.instrument;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class InstrumentsProviderServiceTest {

    private static final String APPLE_ISIN = "US0378331005";
    private static final byte[] SVG = {1};
    private static final byte[] PNG = {2};

    private final XtbInstrumentListService instrumentListService = mock(XtbInstrumentListService.class);
    private final IsinFetchingService isinFetchingService = mock(IsinFetchingService.class);
    private final LogoFetchingService logoFetchingService = mock(LogoFetchingService.class);
    private final ExecutorService executor = Executors.newFixedThreadPool(2);

    @AfterEach
    void tearDown() {
        executor.close();
    }

    private InstrumentsProviderService service(boolean fetchIsins) {
        var properties = new XtbProperties("http://i", "http://l", "http://s", "agent",
                List.of("cashstocks"), List.of(), 500, fetchIsins);
        return new InstrumentsProviderService(instrumentListService, isinFetchingService, logoFetchingService,
                properties, executor);
    }

    @Test
    void addsIsinAndLogos() {
        when(instrumentListService.fetchInstruments()).thenReturn(List.of(instrument("AAPL.US", "apple-us", "US")));
        when(isinFetchingService.getIsin("apple-us")).thenReturn(Optional.of(APPLE_ISIN));
        when(logoFetchingService.getLogos("AAPL.US")).thenReturn(Optional.of(new FetchedLogos(SVG, PNG)));

        FetchedInstrument result = service(true).fetchAllInstruments().getFirst();

        assertThat(result.symbol()).isEqualTo("AAPL.US");
        assertThat(result.instrumentByBranchSlug()).isEqualTo("apple-us");
        assertThat(result.isin()).isEqualTo(APPLE_ISIN);
        assertThat(result.logoSvg()).isEqualTo(SVG);
        assertThat(result.logoPng()).isEqualTo(PNG);
    }

    @Test
    void skipsIsinPagesWhenDisabled() {
        when(instrumentListService.fetchInstruments()).thenReturn(List.of(instrument("AAPL.US", "apple-us", "US")));
        when(logoFetchingService.getLogos("AAPL.US")).thenReturn(Optional.empty());

        FetchedInstrument result = service(false).fetchAllInstruments().getFirst();

        assertThat(result.isin()).isNull();
        verifyNoInteractions(isinFetchingService);
    }

    @Test
    void keepsOrderOfInstruments() {
        when(instrumentListService.fetchInstruments()).thenReturn(List.of(
                instrument("A.US", "a", "US"), instrument("B.US", "b", "US"), instrument("C.US", "c", "US")));
        when(isinFetchingService.getIsin(anyString())).thenReturn(Optional.empty());
        when(logoFetchingService.getLogos(anyString())).thenReturn(Optional.empty());

        assertThat(service(true).fetchAllInstruments())
                .extracting(FetchedInstrument::symbol)
                .containsExactly("A.US", "B.US", "C.US");
    }

    @Test
    void survivesFailuresOfSingleSources() {
        when(instrumentListService.fetchInstruments()).thenReturn(List.of(instrument("AAPL.US", "apple-us", "US")));
        when(isinFetchingService.getIsin("apple-us")).thenThrow(new IllegalStateException("HTTP 500"));
        when(logoFetchingService.getLogos("AAPL.US")).thenThrow(new IllegalStateException("HTTP 503"));

        FetchedInstrument result = service(true).fetchAllInstruments().getFirst();

        assertThat(result.symbol()).isEqualTo("AAPL.US");
        assertThat(result.isin()).isNull();
        assertThat(result.logoSvg()).isNull();
        assertThat(result.logoPng()).isNull();
    }
}
