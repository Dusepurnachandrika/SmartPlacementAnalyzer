package com.smartplacement.coding;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(CodeExecutionProperties.class)
public class CodeExecutionConfiguration {

    @Bean
    public RestClient pistonHttpRestClient(
            CodeExecutionProperties properties) {
        URI baseUri = URI.create(properties.getPistonBaseUrl());
        if (!("http".equalsIgnoreCase(baseUri.getScheme()) || "https".equalsIgnoreCase(baseUri.getScheme()))
                || baseUri.getHost() == null
                || baseUri.getUserInfo() != null
                || baseUri.getQuery() != null
                || baseUri.getFragment() != null) {
            throw new IllegalStateException("app.coding.execution.piston-base-url must be an HTTP(S) origin or base path");
        }

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofMillis(properties.getConnectTimeoutMs()));
        requestFactory.setReadTimeout(Duration.ofMillis(properties.getResponseTimeoutMs()));
        return RestClient.builder()
                .baseUrl(properties.getPistonBaseUrl())
                .requestFactory(requestFactory)
                .build();
    }
}
