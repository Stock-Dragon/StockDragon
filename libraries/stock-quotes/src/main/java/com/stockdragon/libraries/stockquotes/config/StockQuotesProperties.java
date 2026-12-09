package com.stockdragon.libraries.stockquotes.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "stock-quotes")
public record StockQuotesProperties(
        @NotNull @DefaultValue("PT30S") Duration cacheTtl,
        @Positive @DefaultValue("180") int rateLimitPerMinute
) {}
