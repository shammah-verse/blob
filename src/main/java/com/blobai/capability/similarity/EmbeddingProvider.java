package com.blobai.capability.similarity;

/**
 * Abstraction over an embedding model.
 *
 * <p>Implementations may call a real LLM API (OpenAI, Cohere, a local model,
 * etc.) or return a deterministic stub for testing. The contract is intentionally
 * minimal: given a text string, return a fixed-length float array. Callers must
 * not assume any particular dimensionality; use {@link #dimensions()} to
 * allocate buffers.
 */
public interface EmbeddingProvider {

    /**
     * Produces an embedding vector for the supplied text.
     *
     * @param text the text to embed; must not be null or blank
     * @return a float array of length {@link #dimensions()}
     */
    float[] embed(String text);

    /** Dimensionality of every vector this provider produces. */
    int dimensions();

    /** Stable identifier for the model/configuration (stored alongside embeddings). */
    String modelId();
}
