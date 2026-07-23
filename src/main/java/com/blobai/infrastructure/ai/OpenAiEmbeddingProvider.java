package com.blobai.infrastructure.ai;

import com.blobai.capability.similarity.EmbeddingProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;

/**
 * Production embedding provider backed by the OpenAI embeddings API
 * (text-embedding-3-small by default).
 *
 * <p>Declared {@link Primary} so it replaces {@link com.blobai.capability.similarity.StubEmbeddingProvider}
 * when {@code blobai.openai.api-key} is set. Retries transient HTTP errors up to
 * {@code blobai.openai.max-retries} times with exponential back-off.
 */
@Primary
@Component
@ConditionalOnProperty(name = "blobai.openai.api-key")
public class OpenAiEmbeddingProvider implements EmbeddingProvider {

    private final RestClient restClient;
    private final OpenAiProperties properties;

    public OpenAiEmbeddingProvider(RestClient openAiRestClient, OpenAiProperties properties) {
        this.restClient = openAiRestClient;
        this.properties = properties;
    }

    @Override
    @Retryable(retryFor = RestClientException.class,
               maxAttemptsExpression = "${blobai.openai.max-retries:3}",
               backoff = @Backoff(delay = 500, multiplier = 2))
    public float[] embed(String text) {
        EmbeddingRequest request = new EmbeddingRequest(
                text, properties.embeddingModel(), properties.embeddingDimensions());

        EmbeddingResponse response = restClient.post()
                .uri("/embeddings")
                .body(request)
                .retrieve()
                .body(EmbeddingResponse.class);

        if (response == null || response.data() == null || response.data().isEmpty()) {
            throw new EmbeddingException("OpenAI returned empty embedding response for input");
        }

        List<Float> values = response.data().get(0).embedding();
        float[] result = new float[values.size()];
        for (int i = 0; i < values.size(); i++) {
            result[i] = values.get(i);
        }
        return result;
    }

    @Override
    public int dimensions() {
        return properties.embeddingDimensions();
    }

    @Override
    public String modelId() {
        return properties.embeddingModel();
    }

    // ---- wire format records ----

    record EmbeddingRequest(String input, String model, Integer dimensions) {}

    record EmbeddingResponse(List<EmbeddingData> data, Usage usage) {
        record EmbeddingData(List<Float> embedding, int index) {}
        record Usage(int promptTokens, int totalTokens) {}
    }
}
