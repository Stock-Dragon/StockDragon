package com.stockdragon.libraries.stockquotes.exception;

public class StockQuotesException extends RuntimeException {

    public StockQuotesException(String message) {
        super(message);
    }

    public StockQuotesException(String message, Throwable cause) {
        super(message, cause);
    }
}
