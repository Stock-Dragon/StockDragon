package com.stockdragon.libraries.stockquotes.api;

import com.stockdragon.libraries.stockquotes.model.dto.StockQuote;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

public interface LiveQuotesService {

    Optional<StockQuote> findQuote(String symbol);

    StockQuote getQuote(String symbol);

    Map<String, StockQuote> getQuotes(Collection<String> symbols);
}
