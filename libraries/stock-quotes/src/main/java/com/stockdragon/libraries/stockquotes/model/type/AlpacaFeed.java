package com.stockdragon.libraries.stockquotes.model.type;

import com.fasterxml.jackson.annotation.JsonValue;

public enum AlpacaFeed {
    IEX("iex"),
    DELAYED_SIP("delayed_sip"),
    SIP("sip");

    private final String apiValue;

    AlpacaFeed(String apiValue) {
        this.apiValue = apiValue;
    }

    @JsonValue
    public String apiValue() {
        return apiValue;
    }
}
