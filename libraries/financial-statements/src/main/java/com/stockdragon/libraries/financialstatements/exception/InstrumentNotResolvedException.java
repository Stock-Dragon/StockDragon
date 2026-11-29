package com.stockdragon.libraries.financialstatements.exception;

public class InstrumentNotResolvedException extends RuntimeException {

    public InstrumentNotResolvedException(String ticker) {
        super("Cannot resolve ticker %s: not found in SEC".formatted(ticker));
    }
}
