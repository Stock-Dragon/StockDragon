package com.stockdragon.libraries.instrumentsprovider.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(XtbProperties.class)
public class XtbRestClientConfig {

    @Bean
    protected RestClient xtbInstrumentsRestClient(XtbProperties properties) {
        return RestClient.builder()
                .baseUrl(properties.instrumentsBaseUrl())
                .defaultHeader(HttpHeaders.USER_AGENT, properties.userAgent())
                .build();
    }

    @Bean
    protected RestClient xtbLogosRestClient(XtbProperties properties) {
        return RestClient.builder()
                .baseUrl(properties.logosBaseUrl())
                .defaultHeader(HttpHeaders.USER_AGENT, properties.userAgent())
                .build();
    }

    @Bean
    protected RestClient xtbIsinsRestClient(XtbProperties properties) {
        return RestClient.builder()
                .baseUrl(properties.isinsBaseUrl())
                .defaultHeader(HttpHeaders.USER_AGENT, properties.userAgent())
                .build();
    }
}
