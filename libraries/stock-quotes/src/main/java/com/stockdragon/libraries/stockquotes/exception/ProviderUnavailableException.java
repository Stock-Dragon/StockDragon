package com.stockdragon.libraries.stockquotes.exception;

public class ProviderUnavailableException extends StockQuotesException {

    public ProviderUnavailableException(String message) {
        super(message);
    }

    public ProviderUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
