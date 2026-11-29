package com.stockdragon.libraries.instrumentsprovider.model.dto;

import lombok.Builder;

@Builder
public record FetchedLogos(
        byte[] logoSvg,
        byte[] logoPng
) {}
