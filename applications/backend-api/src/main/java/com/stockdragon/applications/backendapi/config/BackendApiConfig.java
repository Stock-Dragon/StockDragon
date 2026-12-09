package com.stockdragon.applications.backendapi.config;

import com.stockdragon.libraries.financialstatements.config.FinancialStatementsConfig;
import com.stockdragon.libraries.instrumentsprovider.config.InstrumentsProviderConfig;
import com.stockdragon.libraries.seaweed.config.SeaweedConfig;
import com.stockdragon.libraries.stockquotes.config.StockQuotesConfig;
import com.stockdragon.modules.auth.config.AuthConfig;
import com.stockdragon.modules.task.config.TaskConfig;
import com.stockdragon.modules.wallet.config.WalletConfig;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Import({
        AuthConfig.class,
        WalletConfig.class,
        TaskConfig.class,
        FinancialStatementsConfig.class,
        InstrumentsProviderConfig.class,
        SeaweedConfig.class,
        StockQuotesConfig.class
})
@Configuration
public class BackendApiConfig {
}
