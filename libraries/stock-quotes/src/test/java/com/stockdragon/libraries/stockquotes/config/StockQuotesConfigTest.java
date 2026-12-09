package com.stockdragon.libraries.stockquotes.config;

import com.stockdragon.libraries.stockquotes.api.LiveQuotesService;
import com.stockdragon.libraries.stockquotes.model.type.AlpacaFeed;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.ConfigurationPropertiesAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class StockQuotesConfigTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    ConfigurationPropertiesAutoConfiguration.class, ValidationAutoConfiguration.class))
            .withUserConfiguration(StockQuotesConfig.class)
            .withPropertyValues(
                    "stock-quotes.alpaca.api-key-id=test-key-id",
                    "stock-quotes.alpaca.api-secret-key=test-secret-key"
            );

    @Test
    void wiresLiveQuotesService() {
        contextRunner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).hasSingleBean(LiveQuotesService.class);
        });
    }

    @Test
    void appliesDefaults() {
        contextRunner.run(context -> {
            var stockQuotes = context.getBean(StockQuotesProperties.class);
            assertThat(stockQuotes.cacheTtl()).isEqualTo(Duration.ofSeconds(30));
            assertThat(stockQuotes.rateLimitPerMinute()).isEqualTo(180);

            var alpaca = context.getBean(AlpacaProperties.class);
            assertThat(alpaca.baseUrl()).isEqualTo("https://data.alpaca.markets");
            assertThat(alpaca.feed()).isEqualTo(AlpacaFeed.IEX);
            assertThat(alpaca.batchSize()).isEqualTo(100);
            assertThat(alpaca.connectTimeout()).isEqualTo(Duration.ofSeconds(5));
            assertThat(alpaca.readTimeout()).isEqualTo(Duration.ofSeconds(10));
        });
    }

    @Test
    void failsWithoutApiKeyId() {
        contextRunner
                .withPropertyValues("stock-quotes.alpaca.api-key-id=")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void failsWithoutApiSecretKey() {
        contextRunner
                .withPropertyValues("stock-quotes.alpaca.api-secret-key=")
                .run(context -> assertThat(context).hasFailed());
    }
}
