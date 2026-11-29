package com.stockdragon.libraries.instrumentsprovider;

import com.stockdragon.libraries.instrumentsprovider.model.dto.FetchedInstrument;

public final class InstrumentFixtures {

    private InstrumentFixtures() {
    }

    public static FetchedInstrument instrument(String symbol, String branchSlug, String countrySymbol) {
        return new FetchedInstrument(
                symbol, symbol, symbol, symbol, null,
                "cashstocks", "Cash Stocks", branchSlug, branchSlug, symbol,
                null, null, null, null, null,
                null, null, "1", false, false,
                false, false, null, countrySymbol, null,
                null, null, null, null, null,
                null, null, null, null, null,
                "cashstocks", null, null, null, symbol,
                symbol, null, null, "cashstocks",
                null, null, null
        );
    }
}
