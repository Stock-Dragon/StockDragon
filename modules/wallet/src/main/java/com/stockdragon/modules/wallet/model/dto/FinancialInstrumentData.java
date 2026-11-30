package com.stockdragon.modules.wallet.model.dto;

public record FinancialInstrumentData(
        String symbol,
        String name,
        String isin,
        String typeSlug,
        String countrySymbol,
        String stockMarket,
        String currencyCode,
        String logoFileId
) {}
