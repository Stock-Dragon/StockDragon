package com.stockdragon.libraries.financialstatements.service;

import com.stockdragon.libraries.financialstatements.client.EdgarCompanyFactsClient;
import com.stockdragon.libraries.financialstatements.model.dto.IngestionResult;
import com.stockdragon.libraries.financialstatements.model.type.IngestionStatus;
import com.stockdragon.libraries.financialstatements.model.type.StoreOutcome;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClientException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class IngestionServiceTest {

    private static final String TICKER = "AAPL";
    private static final long CIK = 320193L;

    private final TickerCikLookupService tickerCikLookup = mock(TickerCikLookupService.class);
    private final EdgarCompanyFactsClient edgarClient = mock(EdgarCompanyFactsClient.class);
    private final RawPayloadStoreService store = mock(RawPayloadStoreService.class);
    private final IngestionService service = new IngestionService(tickerCikLookup, edgarClient, store);

    @Test
    void fetched() {
        when(tickerCikLookup.findCik(TICKER)).thenReturn(Optional.of(CIK));
        when(edgarClient.fetchCompanyFacts(CIK)).thenReturn("{}");
        when(store.store("EDGAR", "320193", "companyfacts", "{}")).thenReturn(StoreOutcome.STORED);

        IngestionResult result = service.ingest(TICKER);

        assertThat(result.status()).isEqualTo(IngestionStatus.FETCHED);
        assertThat(result.ticker()).isEqualTo(TICKER);
        assertThat(result.cik()).isEqualTo(CIK);
    }

    @Test
    void unchanged() {
        when(tickerCikLookup.findCik(TICKER)).thenReturn(Optional.of(CIK));
        when(edgarClient.fetchCompanyFacts(CIK)).thenReturn("{}");
        when(store.store("EDGAR", "320193", "companyfacts", "{}")).thenReturn(StoreOutcome.UNCHANGED);

        assertThat(service.ingest(TICKER).status()).isEqualTo(IngestionStatus.UNCHANGED);
    }

    @Test
    void unresolved() {
        when(tickerCikLookup.findCik("PSZKF")).thenReturn(Optional.empty());

        IngestionResult result = service.ingest("PSZKF");

        assertThat(result.status()).isEqualTo(IngestionStatus.UNRESOLVED);
        assertThat(result.reason()).isEqualTo("TICKER_NOT_IN_SEC");
        verifyNoInteractions(edgarClient, store);
    }

    @Test
    void edgarFailure() {
        when(tickerCikLookup.findCik(TICKER)).thenReturn(Optional.of(CIK));
        when(edgarClient.fetchCompanyFacts(CIK)).thenThrow(new RestClientException("boom"));

        IngestionResult result = service.ingest(TICKER);

        assertThat(result.status()).isEqualTo(IngestionStatus.FAILED);
        assertThat(result.cik()).isEqualTo(CIK);
        verifyNoInteractions(store);
    }

    @Test
    void resolutionFailure() {
        when(tickerCikLookup.findCik(TICKER)).thenThrow(new RestClientException("SEC unavailable"));

        IngestionResult result = service.ingest(TICKER);

        assertThat(result.status()).isEqualTo(IngestionStatus.FAILED);
        assertThat(result.reason()).startsWith("RESOLUTION_ERROR");
        assertThat(result.cik()).isNull();
    }
}
