package com.stockdragon.libraries.stockquotes.client.alpaca.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record AlpacaQuoteDto(
        Instant t,
        String ax,
        BigDecimal ap,
        Long as,
        String bx,
        BigDecimal bp,
        Long bs,
        List<String> c,
        String z
) {}
