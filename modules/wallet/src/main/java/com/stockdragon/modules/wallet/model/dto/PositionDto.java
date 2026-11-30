package com.stockdragon.modules.wallet.model.dto;

import java.math.BigDecimal;

public record PositionDto(
        String positionId,
        FinancialInstrumentDto financialInstrument,
        BigDecimal quantity
) {}
