package com.stockdragon.libraries.instrumentsprovider.service;

import com.stockdragon.libraries.instrumentsprovider.client.XtbInstrumentsClient;
import com.stockdragon.libraries.instrumentsprovider.config.XtbProperties;
import com.stockdragon.libraries.instrumentsprovider.model.dto.FetchedInstrument;
import com.stockdragon.libraries.instrumentsprovider.model.dto.InstrumentSpecificationPage;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static com.stockdragon.libraries.instrumentsprovider.InstrumentFixtures.instrument;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class XtbInstrumentListServiceTest {

    private static final int PAGE_SIZE = 2;

    private final XtbInstrumentsClient client = mock(XtbInstrumentsClient.class);

    private XtbInstrumentListService service(List<String> typeSlugs, List<String> countries) {
        var properties = new XtbProperties("http://i", "http://l", "http://s", "agent", typeSlugs, countries, PAGE_SIZE, false);
        return new XtbInstrumentListService(client, properties);
    }

    private static InstrumentSpecificationPage page(FetchedInstrument... items) {
        return new InstrumentSpecificationPage(Map.of(), List.of(items));
    }

    @Test
    void pagesUntilShortPage() {
        when(client.fetchInstrumentCounts()).thenReturn(Map.of("cashstocks", 3));
        when(client.fetchPage("cashstocks", 1, PAGE_SIZE))
                .thenReturn(page(instrument("A.US", "a", "US"), instrument("B.US", "b", "US")));
        when(client.fetchPage("cashstocks", 2, PAGE_SIZE)).thenReturn(page(instrument("C.US", "c", "US")));

        var result = service(List.of("cashstocks"), List.of()).fetchInstruments();

        assertThat(result).extracting(FetchedInstrument::symbol).containsExactly("A.US", "B.US", "C.US");
        verify(client, never()).fetchPage("cashstocks", 3, PAGE_SIZE);
    }

    @Test
    void stopsOnEmptyPage() {
        when(client.fetchInstrumentCounts()).thenReturn(Map.of("cashstocks", 2));
        when(client.fetchPage("cashstocks", 1, PAGE_SIZE))
                .thenReturn(page(instrument("A.US", "a", "US"), instrument("B.US", "b", "US")));
        when(client.fetchPage("cashstocks", 2, PAGE_SIZE)).thenReturn(page());

        assertThat(service(List.of("cashstocks"), List.of()).fetchInstruments()).hasSize(2);
    }

    @Test
    void stopsWhenApiIgnoresPaging() {
        when(client.fetchInstrumentCounts()).thenReturn(Map.of("cashstocks", 2));
        when(client.fetchPage(eq("cashstocks"), anyInt(), eq(PAGE_SIZE)))
                .thenReturn(page(instrument("A.US", "a", "US"), instrument("B.US", "b", "US")));

        var result = service(List.of("cashstocks"), List.of()).fetchInstruments();

        assertThat(result).hasSize(2);
        verify(client, times(3)).fetchPage(eq("cashstocks"), anyInt(), eq(PAGE_SIZE));
    }

    @Test
    void filtersByCountry() {
        when(client.fetchInstrumentCounts()).thenReturn(Map.of("cashstocks", 2));
        when(client.fetchPage("cashstocks", 1, PAGE_SIZE))
                .thenReturn(page(instrument("A.US", "a", "US"), instrument("01C.PL", "c", "PL")));
        when(client.fetchPage("cashstocks", 2, PAGE_SIZE)).thenReturn(page());

        var result = service(List.of("cashstocks"), List.of("US")).fetchInstruments();

        assertThat(result).extracting(FetchedInstrument::symbol).containsExactly("A.US");
    }

    @Test
    void skipsInstrumentsWithoutCountryWhenFilteringByCountry() {
        when(client.fetchInstrumentCounts()).thenReturn(Map.of("cashstocks", 2));
        when(client.fetchPage("cashstocks", 1, PAGE_SIZE))
                .thenReturn(page(instrument("A.US", "a", "US"), instrument("X", "x", null)));
        when(client.fetchPage("cashstocks", 2, PAGE_SIZE)).thenReturn(page());

        var result = service(List.of("cashstocks"), List.of("US")).fetchInstruments();

        assertThat(result).extracting(FetchedInstrument::symbol).containsExactly("A.US");
    }

    @Test
    void skipsTypeUnknownToXtb() {
        when(client.fetchInstrumentCounts()).thenReturn(Map.of("etfs", 10));

        assertThat(service(List.of("cashstocks"), List.of()).fetchInstruments()).isEmpty();
        verify(client, never()).fetchPage(eq("cashstocks"), anyInt(), anyInt());
    }
}
