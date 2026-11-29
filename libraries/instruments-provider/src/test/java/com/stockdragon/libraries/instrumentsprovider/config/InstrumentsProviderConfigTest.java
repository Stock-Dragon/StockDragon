package com.stockdragon.libraries.instrumentsprovider.config;

import com.stockdragon.libraries.instrumentsprovider.api.InstrumentsFetchingService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.ConfigurationPropertiesAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration;

import static org.assertj.core.api.Assertions.assertThat;

class InstrumentsProviderConfigTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    ConfigurationPropertiesAutoConfiguration.class, ValidationAutoConfiguration.class))
            .withUserConfiguration(InstrumentsProviderConfig.class)
            .withPropertyValues(
                    "instruments-provider.xtb.instruments-base-url=http://xtb.test/instrument-specification",
                    "instruments-provider.xtb.logos-base-url=http://logos.test",
                    "instruments-provider.xtb.isins-base-url=http://xtb.test",
                    "instruments-provider.xtb.user-agent=Mozilla/5.0",
                    "instruments-provider.xtb.country-symbols=US"
            );

    @Test
    void wiresInstrumentsFetchingService() {
        contextRunner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).hasSingleBean(InstrumentsFetchingService.class);
        });
    }

    @Test
    void appliesDefaults() {
        contextRunner.run(context -> {
            var xtb = context.getBean(XtbProperties.class);
            assertThat(xtb.typeSlugs()).containsExactly("cashstocks");
            assertThat(xtb.countrySymbols()).containsExactly("US");
            assertThat(xtb.pageSize()).isEqualTo(500);
            assertThat(xtb.fetchIsins()).isFalse();
            assertThat(context.getBean(InstrumentsProviderProperties.class).parallelism()).isEqualTo(4);
        });
    }

    @Test
    void failsWithoutRequiredUrl() {
        contextRunner
                .withPropertyValues("instruments-provider.xtb.logos-base-url=")
                .run(context -> assertThat(context).hasFailed());
    }
}
