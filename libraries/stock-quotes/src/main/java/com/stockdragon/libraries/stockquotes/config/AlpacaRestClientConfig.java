package com.stockdragon.libraries.stockquotes.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

@Configuration
@EnableConfigurationProperties(AlpacaProperties.class)
public class AlpacaRestClientConfig {

    public static final String HEADER_API_KEY_ID = "APCA-API-KEY-ID";
    public static final String HEADER_API_SECRET_KEY = "APCA-API-SECRET-KEY";

    @Bean
    protected RestClient alpacaRestClient(AlpacaProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.connectTimeout())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.readTimeout());
        return RestClient.builder()
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory)
                .defaultHeader(HEADER_API_KEY_ID, properties.apiKeyId())
                .defaultHeader(HEADER_API_SECRET_KEY, properties.apiSecretKey())
                .build();
    }
}
