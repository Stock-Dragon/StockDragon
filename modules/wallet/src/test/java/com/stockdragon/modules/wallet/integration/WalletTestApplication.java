package com.stockdragon.modules.wallet.integration;

import com.stockdragon.modules.auth.config.AuthConfig;
import com.stockdragon.modules.wallet.config.WalletConfig;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

@SpringBootApplication
@Import({AuthConfig.class, WalletConfig.class})
public class WalletTestApplication {
}
