package com.stockdragon.libraries.instrumentsprovider.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
@ComponentScan(
        basePackages = {"com.stockdragon.libraries.instrumentsprovider"},
        excludeFilters = {@ComponentScan.Filter(type = FilterType.ANNOTATION, value = Configuration.class)}
)
@EnableConfigurationProperties(InstrumentsProviderProperties.class)
@Import(XtbRestClientConfig.class)
public class InstrumentsProviderConfig {

    @Bean(destroyMethod = "close")
    protected ExecutorService instrumentsProviderExecutor(InstrumentsProviderProperties properties) {
        return Executors.newFixedThreadPool(properties.parallelism());
    }
}
