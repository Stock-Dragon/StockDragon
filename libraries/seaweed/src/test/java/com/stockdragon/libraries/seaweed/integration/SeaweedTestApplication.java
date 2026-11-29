package com.stockdragon.libraries.seaweed.integration;

import com.stockdragon.libraries.seaweed.config.SeaweedConfig;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

@SpringBootApplication
@Import(SeaweedConfig.class)
public class SeaweedTestApplication {
}
