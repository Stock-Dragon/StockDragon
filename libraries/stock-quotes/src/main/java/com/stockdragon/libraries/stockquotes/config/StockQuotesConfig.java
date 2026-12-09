package com.stockdragon.libraries.stockquotes.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;

import java.time.Clock;

@Configuration
@ComponentScan(
        basePackages = {"com.stockdragon.libraries.stockquotes"},
        excludeFilters = {@ComponentScan.Filter(type = FilterType.ANNOTATION, value = Configuration.class)}
)
@EnableConfigurationProperties(StockQuotesProperties.class)
@Import(AlpacaRestClientConfig.class)
public class StockQuotesConfig {

    @Bean
    @ConditionalOnMissingBean(Clock.class)
    protected Clock stockQuotesClock() {
        return Clock.systemUTC();
    }
}
