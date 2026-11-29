package com.stockdragon.applications.backendapi.config;

import com.stockdragon.libraries.financialstatements.config.FinancialStatementsConfig;
import com.stockdragon.libraries.instrumentsprovider.config.InstrumentsProviderConfig;
import com.stockdragon.modules.auth.config.AuthConfig;
import com.stockdragon.modules.wallet.config.WalletConfig;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Import({
        AuthConfig.class,
        WalletConfig.class,
        FinancialStatementsConfig.class,
        InstrumentsProviderConfig.class
})
@Configuration
public class BackendApiConfig {
}
