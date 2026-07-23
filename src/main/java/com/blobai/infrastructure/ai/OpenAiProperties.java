package com.blobai.infrastructure.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Configuration for the OpenAI embeddings API.
 * All values are supplied via environment variables; nothing is hardcoded.
 */
@ConfigurationProperties(prefix = "blobai.openai")
public record OpenAiProperties(
        String apiKey,
        String embeddingModel,
        int embeddingDimensions,
        Duration timeout,
        int maxRetries
) {
    public OpenAiProperties {
        if (embeddingModel == null || embeddingModel.isBlank()) {
            embeddingModel = "text-embedding-3-small";
        }
        if (embeddingDimensions <= 0) {
            embeddingDimensions = 1536;
        }
        if (timeout == null) {
            timeout = Duration.ofSeconds(10);
        }
        if (maxRetries <= 0) {
            maxRetries = 3;
        }
    }
}
