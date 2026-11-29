package com.stockdragon.libraries.financialstatements.model.dto;

import com.stockdragon.libraries.financialstatements.model.type.IngestionStatus;

public record IngestionResult(IngestionStatus status, String ticker, Long cik, String reason) {

    public static IngestionResult of(IngestionStatus status, String ticker, Long cik) {
        return new IngestionResult(status, ticker, cik, null);
    }

    public static IngestionResult unresolved(String ticker, String reason) {
        return new IngestionResult(IngestionStatus.UNRESOLVED, ticker, null, reason);
    }

    public static IngestionResult failed(String ticker, Long cik, String reason) {
        return new IngestionResult(IngestionStatus.FAILED, ticker, cik, reason);
    }
}
