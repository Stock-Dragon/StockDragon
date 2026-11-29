package com.stockdragon.libraries.financialstatements.service;

import com.stockdragon.libraries.financialstatements.api.FinancialStatementsQuery;
import com.stockdragon.libraries.financialstatements.exception.InstrumentNotResolvedException;
import com.stockdragon.libraries.financialstatements.model.dto.AnnualFact;
import com.stockdragon.libraries.financialstatements.model.type.CanonicalItem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FinancialStatementsQueryService implements FinancialStatementsQuery {

    private final TickerCikLookupService tickerCikLookupService;
    private final CompanyFactsParserService companyFactsParserService;

    @Override
    public List<AnnualFact> getAnnualFacts(String ticker, CanonicalItem item, FactsSelectorService.RestatementPolicy policy) {
        long cik = tickerCikLookupService.findCik(ticker)
                .orElseThrow(() -> new InstrumentNotResolvedException(ticker));
        return companyFactsParserService.parse(cik, policy)
                .getOrDefault(item, List.of());
    }
}
