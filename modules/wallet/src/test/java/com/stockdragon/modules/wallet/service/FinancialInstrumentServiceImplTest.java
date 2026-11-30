package com.stockdragon.modules.wallet.service;

import com.stockdragon.modules.wallet.exception.FinancialInstrumentNotFoundException;
import com.stockdragon.modules.wallet.model.dto.FinancialInstrumentData;
import com.stockdragon.modules.wallet.model.dto.PageResponse;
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

import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FinancialInstrumentServiceImplTest {

    @Mock
    private FinancialInstrumentRepository repository;
    @Mock
    private FinancialInstrumentMapper mapper;

    @Captor
    private ArgumentCaptor<Iterable<FinancialInstrument>> savedCaptor;

    private FinancialInstrumentServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new FinancialInstrumentServiceImpl(repository, mapper);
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

    @Test
    void listsAllInstrumentsSortedBySymbolWhenQueryIsBlank() {
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        when(repository.findAll(pageable.capture())).thenReturn(new PageImpl<>(List.of(), PageRequest.of(2, 100), 250));
        when(mapper.toDtos(List.of())).thenReturn(List.of());

        PageResponse<?> response = service.getInstruments(" ", 2, 500);

        assertThat(pageable.getValue().getPageNumber()).isEqualTo(2);
        assertThat(pageable.getValue().getPageSize()).isEqualTo(100);
        assertThat(pageable.getValue().getSort().getOrderFor("symbol")).isNotNull();
        assertThat(response.totalElements()).isEqualTo(250);
        assertThat(response.totalPages()).isEqualTo(3);
        verify(repository, never()).search(any(), any());
    }

    @Test
    void searchesWithEscapedLowercasePattern() {
        when(repository.search(eq("%a\\_b\\%c%"), any())).thenReturn(new PageImpl<>(List.of()));
        when(mapper.toDtos(List.of())).thenReturn(List.of());

        service.getInstruments("  A_b%C ", 0, 20);

        verify(repository).search(eq("%a\\_b\\%c%"), any());
    }

    @Test
    void throwsWhenInstrumentNotFound() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getInstrument(id)).isInstanceOf(FinancialInstrumentNotFoundException.class);
    }

    private FinancialInstrumentData data(String symbol, String name, String logoFileId) {
        return new FinancialInstrumentData(symbol, name, null, "cashstocks", "US", "NASDAQ", "USD", logoFileId);
    }
}
