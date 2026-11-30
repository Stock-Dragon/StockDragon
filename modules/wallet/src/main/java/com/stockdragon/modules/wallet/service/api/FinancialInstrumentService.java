package com.stockdragon.modules.wallet.service.api;

import com.stockdragon.modules.wallet.model.dto.FinancialInstrumentData;
import com.stockdragon.modules.wallet.model.dto.FinancialInstrumentSyncResult;

import java.util.List;

public interface FinancialInstrumentService {

    FinancialInstrumentSyncResult upsertAll(List<FinancialInstrumentData> instruments);
}
