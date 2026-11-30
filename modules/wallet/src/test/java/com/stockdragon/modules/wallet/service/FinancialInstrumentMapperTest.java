package com.stockdragon.modules.wallet.service;

import com.stockdragon.libraries.seaweed.api.FileStorage;
import com.stockdragon.libraries.seaweed.exception.FileStorageException;
import com.stockdragon.libraries.seaweed.model.dto.StoredFile;
import com.stockdragon.modules.wallet.model.dto.FinancialInstrumentDto;
import com.stockdragon.modules.wallet.model.persistence.FinancialInstrument;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class FinancialInstrumentMapperTest {

    private static final byte[] SVG = {1};
    private static final byte[] PNG = {2};

    private final FileStorage fileStorage = mock(FileStorage.class);
    private final FinancialInstrumentMapper mapper = new FinancialInstrumentMapper(fileStorage);

    @Test
    void attachesLogosLoadedInOneBatch() {
        FinancialInstrument withLogo = instrument("AAPL.US", "AAPL.US");
        FinancialInstrument withoutLogo = instrument("MSFT.US", null);
        when(fileStorage.getFiles(List.of("AAPL.US.svg", "AAPL.US.png")))
                .thenReturn(List.of(StoredFile.svg("AAPL.US.svg", SVG), StoredFile.png("AAPL.US.png", PNG)));

        List<FinancialInstrumentDto> dtos = mapper.toDtos(List.of(withLogo, withoutLogo));

        assertThat(dtos.get(0).financialInstrumentId()).isEqualTo(withLogo.getId().toString());
        assertThat(dtos.get(0).logoSvg()).isEqualTo(SVG);
        assertThat(dtos.get(0).logoPng()).isEqualTo(PNG);
        assertThat(dtos.get(1).logoSvg()).isNull();
        assertThat(dtos.get(1).logoPng()).isNull();
    }

    @Test
    void skipsStorageWhenNoInstrumentHasLogo() {
        List<FinancialInstrumentDto> dtos = mapper.toDtos(List.of(instrument("MSFT.US", null)));

        assertThat(dtos).singleElement().extracting(FinancialInstrumentDto::symbol).isEqualTo("MSFT.US");
        verifyNoInteractions(fileStorage);
    }

    @Test
    void returnsInstrumentsWithoutLogosWhenStorageFails() {
        when(fileStorage.getFiles(anyList())).thenThrow(new FileStorageException("down", new RuntimeException()));

        FinancialInstrumentDto dto = mapper.toDto(instrument("AAPL.US", "AAPL.US"));

        assertThat(dto.symbol()).isEqualTo("AAPL.US");
        assertThat(dto.logoSvg()).isNull();
        verify(fileStorage).getFiles(anyList());
    }

    private FinancialInstrument instrument(String symbol, String logoFileId) {
        FinancialInstrument instrument = new FinancialInstrument(
                symbol, symbol + " Inc", null, "cashstocks", "US", "NASDAQ", "USD", logoFileId);
        ReflectionTestUtils.setField(instrument, "id", UUID.randomUUID());
        return instrument;
    }
}
