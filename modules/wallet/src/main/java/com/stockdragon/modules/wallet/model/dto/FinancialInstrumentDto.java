package com.stockdragon.modules.wallet.model.dto;

public record FinancialInstrumentDto(
        String financialInstrumentId,
        String symbol,
        String name,
        String isin,
        String typeSlug,
        String countrySymbol,
        String stockMarket,
        String currencyCode,
        byte[] logoSvg,
        byte[] logoPng
) {}
