package com.stockdragon.libraries.instrumentsprovider.model.dto;

import java.util.List;
import java.util.Map;

public record InstrumentSpecificationPage(
        Map<String, Integer> instrumentCounts,
        List<FetchedInstrument> items
) {}
