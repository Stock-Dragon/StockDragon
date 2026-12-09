package com.stockdragon.libraries.stockquotes.client.alpaca.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record AlpacaBarDto(
        Instant t,
        BigDecimal o,
        BigDecimal h,
        BigDecimal l,
        BigDecimal c,
        Long v,
        Long n,
        BigDecimal vw
) {}
