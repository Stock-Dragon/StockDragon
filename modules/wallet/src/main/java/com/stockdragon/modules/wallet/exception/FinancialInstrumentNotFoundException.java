package com.stockdragon.modules.wallet.exception;

import java.util.UUID;

public class FinancialInstrumentNotFoundException extends RuntimeException {

    private static final String MESSAGE = "Financial instrument %s not found";

    public FinancialInstrumentNotFoundException(UUID id) {
        super(MESSAGE.formatted(id));
    }
}
