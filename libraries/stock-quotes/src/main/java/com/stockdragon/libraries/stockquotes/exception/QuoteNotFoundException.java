package com.stockdragon.libraries.stockquotes.exception;

public class QuoteNotFoundException extends StockQuotesException {

    public QuoteNotFoundException(String symbol) {
        super("Live quote not found for symbol: " + symbol);
    }
}
