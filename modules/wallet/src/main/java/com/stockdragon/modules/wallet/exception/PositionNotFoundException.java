package com.stockdragon.modules.wallet.exception;

import java.util.UUID;

public class PositionNotFoundException extends RuntimeException {

    private static final String MESSAGE = "Position %s not found";

    public PositionNotFoundException(UUID id) {
        super(MESSAGE.formatted(id));
    }
}
