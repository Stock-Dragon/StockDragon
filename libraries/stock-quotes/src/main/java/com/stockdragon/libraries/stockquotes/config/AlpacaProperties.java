package com.stockdragon.libraries.stockquotes.config;

import com.stockdragon.libraries.stockquotes.model.type.AlpacaFeed;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "stock-quotes.alpaca")
public record AlpacaProperties(
        @NotBlank @DefaultValue("https://data.alpaca.markets") String baseUrl,
        @NotBlank String apiKeyId,
        @NotBlank String apiSecretKey,
        @NotNull @DefaultValue("IEX") AlpacaFeed feed,
        @Positive @Max(1000) @DefaultValue("100") int batchSize,
        @NotNull @DefaultValue("PT5S") Duration connectTimeout,
        @NotNull @DefaultValue("PT10S") Duration readTimeout
) {}
