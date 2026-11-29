package com.stockdragon.libraries.instrumentsprovider.service;

import com.stockdragon.libraries.instrumentsprovider.client.XtbInstrumentsClient;
import com.stockdragon.libraries.instrumentsprovider.config.XtbProperties;
import com.stockdragon.libraries.instrumentsprovider.model.dto.FetchedInstrument;
import com.stockdragon.libraries.instrumentsprovider.model.dto.InstrumentSpecificationPage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class XtbInstrumentListService {

    private static final String WARN_UNKNOWN_TYPE = "XTB reports no instruments of type {}";
    private static final String WARN_COUNT_MISMATCH = "Fetched {} instruments of type {}, XTB reports {}";

    private final XtbInstrumentsClient xtbInstrumentsClient;
    private final XtbProperties xtbProperties;

    public List<FetchedInstrument> fetchInstruments() {
        Map<String, Integer> counts = xtbInstrumentsClient.fetchInstrumentCounts();
        List<FetchedInstrument> result = new ArrayList<>();
        for (String typeSlug : xtbProperties.typeSlugs()) {
            Integer expected = counts.get(typeSlug);
            if (expected == null) {
                log.warn(WARN_UNKNOWN_TYPE, typeSlug);
                continue;
            }
            Collection<FetchedInstrument> instruments = fetchType(typeSlug, expected);
            if (instruments.size() != expected) {
                log.warn(WARN_COUNT_MISMATCH, instruments.size(), typeSlug, expected);
            }
            instruments.stream().filter(this::isInRequestedCountry).forEach(result::add);
        }
        return result;
    }

    private Collection<FetchedInstrument> fetchType(String typeSlug, int expected) {
        int pageSize = xtbProperties.pageSize();
        int maxPages = expected / pageSize + 2;
        Map<String, FetchedInstrument> bySymbol = new LinkedHashMap<>();
        for (int page = 1; page <= maxPages; page++) {
            List<FetchedInstrument> items = xtbInstrumentsClient.fetchPage(typeSlug, page, pageSize).items();
            items.forEach(item -> bySymbol.putIfAbsent(item.symbol(), item));
            if (items.size() < pageSize) {
                break;
            }
        }
        return bySymbol.values();
    }

    private boolean isInRequestedCountry(FetchedInstrument instrument) {
        List<String> countries = xtbProperties.countrySymbols();
        String country = instrument.instrumentCountrySymbol();
        return countries.isEmpty() || (country != null && countries.contains(country));
    }
}
