package com.stockdragon.libraries.instrumentsprovider.api;

import com.stockdragon.libraries.instrumentsprovider.model.dto.FetchedInstrument;

import java.util.List;

public interface InstrumentsFetchingService {

    List<FetchedInstrument> fetchAllInstruments();
}
