package com.stockdragon.libraries.financialstatements.service;

import com.stockdragon.libraries.financialstatements.exception.InstrumentNotResolvedException;
import com.stockdragon.libraries.financialstatements.model.type.CanonicalItem;
import com.stockdragon.libraries.financialstatements.service.FactsSelectorService.RestatementPolicy;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class FinancialStatementsQueryServiceTest {

    private final TickerCikLookupService tickerCikLookup = mock(TickerCikLookupService.class);
    private final CompanyFactsParserService parser = mock(CompanyFactsParserService.class);
    private final FinancialStatementsQueryService service = new FinancialStatementsQueryService(tickerCikLookup, parser);

    @Test
    void queriesFactsByCikOfTicker() {
        CanonicalItem item = CanonicalItem.values()[0];
        when(tickerCikLookup.findCik("AAPL")).thenReturn(Optional.of(320193L));
        when(parser.parse(320193L, RestatementPolicy.LATEST_RESTATED)).thenReturn(Map.of());

        assertThat(service.getAnnualFacts("AAPL", item)).isEmpty();
    }

    @Test
    void throwsForTickerUnknownToSec() {
        when(tickerCikLookup.findCik("PSZKF")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getAnnualFacts("PSZKF", CanonicalItem.values()[0]))
                .isInstanceOf(InstrumentNotResolvedException.class)
                .hasMessageContaining("PSZKF");
        verifyNoInteractions(parser);
    }
}
