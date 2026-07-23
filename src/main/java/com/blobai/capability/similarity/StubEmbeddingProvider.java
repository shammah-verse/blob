package com.blobai.capability.similarity;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Deterministic stub embedding provider used when no real LLM is configured.
 *
 * <p>Produces a 128-dimensional float vector derived from the text's UTF-8
 * bytes. The values are stable for a given input, so similarity comparisons
 * are consistent within a test run, but the vectors carry no semantic meaning.
 * Replace this bean with a real provider (OpenAI, Cohere, a local model, …)
 * by supplying an alternative {@link EmbeddingProvider} bean with higher
 * precedence.
 */
@Component
@ConditionalOnProperty(name = "blobai.features.vector-similarity.enabled", havingValue = "true")
public class StubEmbeddingProvider implements EmbeddingProvider {

    private static final int DIMENSIONS = 128;
    private static final String MODEL_ID = "stub-v1";

    @Override
    public float[] embed(String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        float[] vector = new float[DIMENSIONS];
        for (int i = 0; i < DIMENSIONS; i++) {
            // Spread byte values across dimensions with a simple hash mix.
            int b = bytes[i % bytes.length] & 0xFF;
            vector[i] = (float) Math.sin(b * (i + 1) * 0.1);
        }
        return normalize(vector);
    }

    @Override
    public int dimensions() {
        return DIMENSIONS;
    }

    @Override
    public String modelId() {
        return MODEL_ID;
    }

    /** L2-normalizes the vector so cosine similarity reduces to a dot product. */
    private float[] normalize(float[] v) {
        double norm = 0.0;
        for (float x : v) norm += (double) x * x;
        norm = Math.sqrt(norm);
        if (norm == 0.0) return v;
        float[] result = Arrays.copyOf(v, v.length);
        for (int i = 0; i < result.length; i++) result[i] /= (float) norm;
        return result;
    }
}
