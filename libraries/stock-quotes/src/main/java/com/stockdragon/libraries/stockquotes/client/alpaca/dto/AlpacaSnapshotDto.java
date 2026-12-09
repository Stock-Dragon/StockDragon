package com.stockdragon.libraries.stockquotes.client.alpaca.dto;

public record AlpacaSnapshotDto(
        AlpacaTradeDto latestTrade,
        AlpacaQuoteDto latestQuote,
        AlpacaBarDto minuteBar,
        AlpacaBarDto dailyBar,
        AlpacaBarDto prevDailyBar
) {}
