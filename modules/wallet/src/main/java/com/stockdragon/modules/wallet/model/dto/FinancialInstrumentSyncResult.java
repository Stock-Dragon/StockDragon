package com.stockdragon.modules.wallet.model.dto;

public record FinancialInstrumentSyncResult(int created, int updated) {

    public static FinancialInstrumentSyncResult empty() {
        return new FinancialInstrumentSyncResult(0, 0);
    }

    public FinancialInstrumentSyncResult plus(FinancialInstrumentSyncResult other) {
        return new FinancialInstrumentSyncResult(created + other.created, updated + other.updated);
    }
}
