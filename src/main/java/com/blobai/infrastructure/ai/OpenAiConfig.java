package com.blobai.infrastructure.ai;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.web.client.RestClient;

/**
 * Wires the OpenAI REST client and enables Spring Retry for external API calls.
 * Only active when blobai.openai.api-key is configured.
 */
@Configuration
@EnableRetry
@EnableConfigurationProperties(OpenAiProperties.class)
@ConditionalOnProperty(name = "blobai.openai.api-key")
public class OpenAiConfig {

    @Bean
    public RestClient openAiRestClient(OpenAiProperties properties) {
        return RestClient.builder()
                .baseUrl("https://api.openai.com/v1")
                .defaultHeader("Authorization", "Bearer " + properties.apiKey())
                .defaultHeader("Content-Type", "application/json")
                .build();
    }
}
