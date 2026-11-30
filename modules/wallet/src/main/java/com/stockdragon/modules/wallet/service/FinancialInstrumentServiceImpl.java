package com.stockdragon.modules.wallet.service;

import com.stockdragon.modules.wallet.exception.FinancialInstrumentNotFoundException;
import com.stockdragon.modules.wallet.model.dto.FinancialInstrumentData;
import com.stockdragon.modules.wallet.model.dto.FinancialInstrumentDto;
import com.stockdragon.modules.wallet.model.dto.FinancialInstrumentSyncResult;
import com.stockdragon.modules.wallet.model.dto.PageResponse;
import com.stockdragon.modules.wallet.model.persistence.FinancialInstrument;
import com.stockdragon.modules.wallet.repository.FinancialInstrumentRepository;
import com.stockdragon.modules.wallet.service.api.FinancialInstrumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FinancialInstrumentServiceImpl implements FinancialInstrumentService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Sort SORT_BY_SYMBOL = Sort.by("symbol");
    private static final String LIKE_ANY = "%";
    private static final String LIKE_ESCAPE = "\\";

    private final FinancialInstrumentRepository financialInstrumentRepository;
    private final FinancialInstrumentMapper financialInstrumentMapper;

    @Override
    @Transactional
    public FinancialInstrumentSyncResult upsertAll(List<FinancialInstrumentData> instruments) {
        List<String> symbols = instruments.stream().map(FinancialInstrumentData::symbol).toList();
        Map<String, FinancialInstrument> bySymbol = financialInstrumentRepository.findAllBySymbolIn(symbols).stream()
                .collect(Collectors.toMap(FinancialInstrument::getSymbol, Function.identity()));
        Map<String, FinancialInstrument> toSave = new LinkedHashMap<>();
        int created = 0;
        int updated = 0;
        for (FinancialInstrumentData data : instruments) {
            FinancialInstrument instrument = bySymbol.get(data.symbol());
            if (instrument == null) {
                instrument = new FinancialInstrument();
                bySymbol.put(data.symbol(), instrument);
                created++;
            } else if (!toSave.containsKey(data.symbol())) {
                updated++;
            }
            apply(instrument, data);
            toSave.put(data.symbol(), instrument);
        }
        financialInstrumentRepository.saveAll(toSave.values());
        return new FinancialInstrumentSyncResult(created, updated);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<FinancialInstrumentDto> getInstruments(String query, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE), SORT_BY_SYMBOL);
        Page<FinancialInstrument> result = query == null || query.isBlank()
                ? financialInstrumentRepository.findAll(pageable)
                : financialInstrumentRepository.search(toLikePattern(query), pageable);
        return PageResponse.of(result, financialInstrumentMapper.toDtos(result.getContent()));
    }

    @Override
    @Transactional(readOnly = true)
    public FinancialInstrumentDto getInstrument(UUID financialInstrumentId) {
        return financialInstrumentRepository.findById(financialInstrumentId)
                .map(financialInstrumentMapper::toDto)
                .orElseThrow(() -> new FinancialInstrumentNotFoundException(financialInstrumentId));
    }

    private String toLikePattern(String query) {
        String escaped = query.trim().toLowerCase(Locale.ROOT)
                .replace(LIKE_ESCAPE, LIKE_ESCAPE + LIKE_ESCAPE)
                .replace(LIKE_ANY, LIKE_ESCAPE + LIKE_ANY)
                .replace("_", LIKE_ESCAPE + "_");
        return LIKE_ANY + escaped + LIKE_ANY;
    }

    private void apply(FinancialInstrument instrument, FinancialInstrumentData data) {
        instrument.setSymbol(data.symbol());
        instrument.setName(data.name());
        instrument.setIsin(data.isin());
        instrument.setTypeSlug(data.typeSlug());
        instrument.setCountrySymbol(data.countrySymbol());
        instrument.setStockMarket(data.stockMarket());
        instrument.setCurrencyCode(data.currencyCode());
        instrument.setLogoFileId(data.logoFileId());
    }
}
