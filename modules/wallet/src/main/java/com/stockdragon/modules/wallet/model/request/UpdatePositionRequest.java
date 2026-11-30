package com.stockdragon.modules.wallet.model.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record UpdatePositionRequest(
        @NotNull @Positive @Digits(integer = 13, fraction = 6) BigDecimal quantity
) {}
