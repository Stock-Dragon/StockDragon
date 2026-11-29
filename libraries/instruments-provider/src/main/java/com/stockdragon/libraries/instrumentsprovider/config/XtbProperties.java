package com.stockdragon.libraries.instrumentsprovider.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Validated
@ConfigurationProperties(prefix = "instruments-provider.xtb")
public record XtbProperties(
        @NotBlank String instrumentsBaseUrl,
        @NotBlank String logosBaseUrl,
        @NotBlank String isinsBaseUrl,
        @NotBlank String userAgent,
        @NotEmpty @DefaultValue("cashstocks") List<String> typeSlugs,
        @DefaultValue List<String> countrySymbols,
        @Positive @Max(1000) @DefaultValue("500") int pageSize,
        @DefaultValue("false") boolean fetchIsins
) {}
