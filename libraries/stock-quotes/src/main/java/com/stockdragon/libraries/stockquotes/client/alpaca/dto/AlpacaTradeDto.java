package com.stockdragon.libraries.stockquotes.client.alpaca.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record AlpacaTradeDto(
        Instant t,
        String x,
        BigDecimal p,
        Long s,
        List<String> c,
        Long i,
        String z,
        String u
) {}
