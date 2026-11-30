package com.stockdragon.modules.wallet.service;

import com.stockdragon.modules.wallet.model.dto.FinancialInstrumentData;
import com.stockdragon.modules.wallet.model.dto.FinancialInstrumentSyncResult;
import com.stockdragon.modules.wallet.model.persistence.FinancialInstrument;
import com.stockdragon.modules.wallet.repository.FinancialInstrumentRepository;
import com.stockdragon.modules.wallet.service.api.FinancialInstrumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FinancialInstrumentServiceImpl implements FinancialInstrumentService {

    private final FinancialInstrumentRepository financialInstrumentRepository;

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
