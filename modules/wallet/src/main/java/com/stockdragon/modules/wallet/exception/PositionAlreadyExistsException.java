package com.stockdragon.modules.wallet.exception;

import java.util.UUID;

public class PositionAlreadyExistsException extends RuntimeException {

    private static final String MESSAGE = "Financial instrument %s is already in the wallet";

    public PositionAlreadyExistsException(UUID id) {
        super(MESSAGE.formatted(id));
    }
}
