package com.stockdragon.modules.task.handler.impl;

import com.stockdragon.libraries.instrumentsprovider.api.InstrumentsFetchingService;
import com.stockdragon.libraries.instrumentsprovider.model.dto.FetchedInstrument;
import com.stockdragon.libraries.seaweed.api.FileStorage;
import com.stockdragon.libraries.seaweed.model.dto.StoredFile;
import com.stockdragon.modules.task.handler.TaskContext;
import com.stockdragon.modules.wallet.model.dto.FinancialInstrumentData;
import com.stockdragon.modules.wallet.model.dto.FinancialInstrumentSyncResult;
import com.stockdragon.modules.wallet.service.api.FinancialInstrumentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InstrumentsSyncTaskHandlerTest {

    private static final byte[] SVG = {1};
    private static final byte[] PNG = {2};

    @Mock
    private InstrumentsFetchingService instrumentsFetchingService;
    @Mock
    private FileStorage fileStorage;
    @Mock
    private FinancialInstrumentService financialInstrumentService;
    @Mock
    private TaskContext context;

    @Captor
    private ArgumentCaptor<List<FinancialInstrumentData>> dataCaptor;
    @Captor
    private ArgumentCaptor<List<StoredFile>> filesCaptor;

    private InstrumentsSyncTaskHandler handler;

    @BeforeEach
    void setUp() {
        handler = new InstrumentsSyncTaskHandler(instrumentsFetchingService, fileStorage, financialInstrumentService);
    }

    @Test
    void storesLogosAndUpsertsInstruments() {
        FetchedInstrument withLogo = instrument("AAPL.US", "Apple Inc").withLogoSvg(SVG).withLogoPng(PNG);
        FetchedInstrument withoutLogo = instrument("MSFT.US", null).withName("MSFT.US");
        when(instrumentsFetchingService.fetchAllInstruments()).thenReturn(List.of(withLogo, withoutLogo));
        when(financialInstrumentService.upsertAll(anyList())).thenReturn(new FinancialInstrumentSyncResult(2, 0));

        handler.execute(context);

        verify(fileStorage).uploadFiles(filesCaptor.capture());
        assertThat(filesCaptor.getValue())
                .extracting(StoredFile::id, StoredFile::contentType)
                .containsExactly(tuple("AAPL.US.svg", StoredFile.SVG), tuple("AAPL.US.png", StoredFile.PNG));
        verify(financialInstrumentService).upsertAll(dataCaptor.capture());
        assertThat(dataCaptor.getValue())
                .extracting(FinancialInstrumentData::symbol, FinancialInstrumentData::name, FinancialInstrumentData::logoFileId)
                .containsExactly(tuple("AAPL.US", "Apple Inc", "AAPL.US"), tuple("MSFT.US", "MSFT.US", null));
        verify(context).reportProgress(0, 2);
        verify(context).reportProgress(2, 2);
        verify(context).log("Created 2 and updated 0 instruments, stored 1 logos");
    }

    @Test
    void skipsInstrumentsWithoutRequiredFields() {
        FetchedInstrument noCurrency = instrument("AAPL.US", "Apple Inc").withCurrencyCode(null);
        FetchedInstrument complete = instrument("MSFT.US", "Microsoft Corp");
        when(instrumentsFetchingService.fetchAllInstruments()).thenReturn(List.of(noCurrency, complete));
        when(financialInstrumentService.upsertAll(anyList())).thenReturn(new FinancialInstrumentSyncResult(1, 0));

        handler.execute(context);

        verify(financialInstrumentService).upsertAll(dataCaptor.capture());
        assertThat(dataCaptor.getValue()).extracting(FinancialInstrumentData::symbol).containsExactly("MSFT.US");
        verify(context).log(contains("skipped 1"));
        verify(fileStorage, never()).uploadFiles(any());
    }

    @Test
    void processesInstrumentsInBatches() {
        int count = InstrumentsSyncTaskHandler.BATCH_SIZE + 1;
        List<FetchedInstrument> instruments = IntStream.range(0, count)
                .mapToObj(i -> instrument("S" + i + ".US", "Company " + i))
                .toList();
        when(instrumentsFetchingService.fetchAllInstruments()).thenReturn(instruments);
        when(financialInstrumentService.upsertAll(anyList())).thenReturn(FinancialInstrumentSyncResult.empty());

        handler.execute(context);

        verify(financialInstrumentService, times(2)).upsertAll(anyList());
        verify(context).reportProgress(InstrumentsSyncTaskHandler.BATCH_SIZE, count);
        verify(context).reportProgress(count, count);
    }

    @Test
    void stopsWhenCancellationIsRequested() {
        when(instrumentsFetchingService.fetchAllInstruments()).thenReturn(List.of(instrument("AAPL.US", "Apple Inc")));
        when(context.isCancellationRequested()).thenReturn(true);

        handler.execute(context);

        verify(financialInstrumentService, never()).upsertAll(any());
        verify(context).log("Cancelled after synchronizing 0 of 1 instruments");
    }

    private FetchedInstrument instrument(String symbol, String companyName) {
        return new FetchedInstrument(
                null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null)
                .withSymbol(symbol)
                .withCompanyName(companyName)
                .withTypeSlug("cashstocks")
                .withInstrumentCountrySymbol("US")
                .withStockMarket("NASDAQ")
                .withCurrencyCode("USD");
    }
}
