package com.stockdragon.modules.wallet.service.api;

import com.stockdragon.modules.wallet.model.dto.FinancialInstrumentData;
import com.stockdragon.modules.wallet.model.dto.FinancialInstrumentDto;
import com.stockdragon.modules.wallet.model.dto.FinancialInstrumentSyncResult;
import com.stockdragon.modules.wallet.model.dto.PageResponse;

import java.util.List;
import java.util.UUID;

public interface FinancialInstrumentService {

    FinancialInstrumentSyncResult upsertAll(List<FinancialInstrumentData> instruments);

    PageResponse<FinancialInstrumentDto> getInstruments(String query, int page, int size);

    FinancialInstrumentDto getInstrument(UUID financialInstrumentId);
}
