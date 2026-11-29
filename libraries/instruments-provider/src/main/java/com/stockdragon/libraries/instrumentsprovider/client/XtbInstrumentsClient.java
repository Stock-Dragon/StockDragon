package com.stockdragon.libraries.instrumentsprovider.client;

import com.stockdragon.libraries.instrumentsprovider.model.dto.InstrumentSpecificationPage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class XtbInstrumentsClient {

    private static final String PAGE_SIZE_PARAM = "pageSize";
    private static final String PAGE_PARAM = "page";
    private static final String TYPE_SLUG_PARAM = "typeSlug";

    private final RestClient xtbInstrumentsRestClient;

    public Map<String, Integer> fetchInstrumentCounts() {
        InstrumentSpecificationPage response = xtbInstrumentsRestClient.get()
                .uri(builder -> builder.queryParam(PAGE_SIZE_PARAM, 1).build())
                .retrieve()
                .body(InstrumentSpecificationPage.class);
        return response == null || response.instrumentCounts() == null ? Map.of() : response.instrumentCounts();
    }

    public InstrumentSpecificationPage fetchPage(String typeSlug, int page, int pageSize) {
        InstrumentSpecificationPage response = xtbInstrumentsRestClient.get()
                .uri(builder -> builder
                        .queryParam(PAGE_SIZE_PARAM, pageSize)
                        .queryParam(PAGE_PARAM, page)
                        .queryParam(TYPE_SLUG_PARAM, typeSlug)
                        .build())
                .retrieve()
                .body(InstrumentSpecificationPage.class);
        if (response == null) {
            return new InstrumentSpecificationPage(Map.of(), List.of());
        }
        return response.items() == null
                ? new InstrumentSpecificationPage(response.instrumentCounts(), List.of())
                : response;
    }
}
