package com.stockdragon.libraries.instrumentsprovider.config;

import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "instruments-provider")
public record InstrumentsProviderProperties(
        @Positive @DefaultValue("4") int parallelism
) {}
