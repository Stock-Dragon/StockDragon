package com.stockdragon.libraries.instrumentsprovider.model.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record Spreads(
        @JsonProperty("spread_target_standard") String spreadTargetStandard,
        @JsonProperty("min_spread_standard") String minSpreadStandard,
        @JsonProperty("swap_point_standard") String swapPointStandard
) {}
