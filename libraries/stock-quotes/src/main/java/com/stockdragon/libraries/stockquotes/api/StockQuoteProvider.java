package com.stockdragon.libraries.stockquotes.api;

import com.stockdragon.libraries.stockquotes.model.dto.StockQuote;

import java.util.Collection;
import java.util.Map;

public interface StockQuoteProvider {

    String getProviderName();

    Map<String, StockQuote> fetchQuotes(Collection<String> normalizedSymbols);
}
