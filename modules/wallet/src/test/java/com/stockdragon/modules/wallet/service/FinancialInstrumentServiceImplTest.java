package com.stockdragon.modules.wallet.service;

import com.stockdragon.modules.wallet.model.dto.FinancialInstrumentData;
import com.stockdragon.modules.wallet.model.dto.FinancialInstrumentSyncResult;
import com.stockdragon.modules.wallet.model.persistence.FinancialInstrument;
import com.stockdragon.modules.wallet.repository.FinancialInstrumentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FinancialInstrumentServiceImplTest {

    @Mock
    private FinancialInstrumentRepository repository;

    @Captor
    private ArgumentCaptor<Iterable<FinancialInstrument>> savedCaptor;

    private FinancialInstrumentServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new FinancialInstrumentServiceImpl(repository);
    }

    @Test
    void createsMissingAndUpdatesExistingInstruments() {
        FinancialInstrument existing = new FinancialInstrument(
                "AAPL.US", "Old name", null, "cashstocks", "US", "NASDAQ", "USD", null);
        when(repository.findAllBySymbolIn(anyCollection())).thenReturn(List.of(existing));

        FinancialInstrumentSyncResult result = service.upsertAll(List.of(
                data("AAPL.US", "Apple Inc", "AAPL.US"),
                data("MSFT.US", "Microsoft Corp", null)));

        assertThat(result).isEqualTo(new FinancialInstrumentSyncResult(1, 1));
        verify(repository).saveAll(savedCaptor.capture());
        assertThat(savedCaptor.getValue())
                .extracting(FinancialInstrument::getSymbol, FinancialInstrument::getName, FinancialInstrument::getLogoFileId)
                .containsExactly(
                        tuple("AAPL.US", "Apple Inc", "AAPL.US"),
                        tuple("MSFT.US", "Microsoft Corp", null));
        assertThat(savedCaptor.getValue()).first().isSameAs(existing);
    }

    @Test
    void savesDuplicatedSymbolOnceWithLastData() {
        when(repository.findAllBySymbolIn(anyCollection())).thenReturn(List.of());

        FinancialInstrumentSyncResult result = service.upsertAll(List.of(
                data("AAPL.US", "First", null),
                data("AAPL.US", "Second", null)));

        assertThat(result).isEqualTo(new FinancialInstrumentSyncResult(1, 0));
        verify(repository).saveAll(savedCaptor.capture());
        assertThat(savedCaptor.getValue()).singleElement()
                .extracting(FinancialInstrument::getName).isEqualTo("Second");
    }

    private FinancialInstrumentData data(String symbol, String name, String logoFileId) {
        return new FinancialInstrumentData(symbol, name, null, "cashstocks", "US", "NASDAQ", "USD", logoFileId);
    }
}
