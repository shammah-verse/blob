package com.blobai.infrastructure.ai;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * WireMock contract tests for {@link OpenAiEmbeddingProvider}.
 *
 * <p>These tests verify the exact wire format sent to and received from the
 * OpenAI embeddings API without making real network calls. They run in CI
 * without any API key. For a live smoke test against the real API, run with
 * {@code -Dtest.openai.live=true} and {@code OPENAI_API_KEY} set.
 */
class OpenAiEmbeddingProviderTest {

    private WireMockServer wireMock;
    private OpenAiEmbeddingProvider provider;

    @BeforeEach
    void setUp() {
        wireMock = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
        wireMock.start();

        OpenAiProperties properties = new OpenAiProperties(
                "test-key", "text-embedding-3-small", 4, Duration.ofSeconds(5), 1);

        // Pin to HTTP/1.1: WireMock serves 1.1 and the JDK client's default
        // HTTP/2 upgrade attempt fails against it with a ClosedChannelException.
        HttpClient httpClient = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();

        RestClient restClient = RestClient.builder()
                .requestFactory(new JdkClientHttpRequestFactory(httpClient))
                .baseUrl("http://localhost:" + wireMock.port() + "/v1")
                .defaultHeader("Authorization", "Bearer test-key")
                .defaultHeader("Content-Type", "application/json")
                .build();

        provider = new OpenAiEmbeddingProvider(restClient, properties);
    }

    @AfterEach
    void tearDown() {
        wireMock.stop();
    }

    @Test
    @DisplayName("sends correct request and parses embedding vector")
    void embedsTextSuccessfully() {
        wireMock.stubFor(post(urlEqualTo("/v1/embeddings"))
                .withRequestBody(matchingJsonPath("$.input", equalTo("Spring Boot JWT Authentication")))
                .withRequestBody(matchingJsonPath("$.model", equalTo("text-embedding-3-small")))
                .willReturn(okJson("""
                        {
                          "data": [{"embedding": [0.1, 0.2, 0.3, 0.4], "index": 0}],
                          "usage": {"prompt_tokens": 5, "total_tokens": 5}
                        }
                        """)));

        float[] result = provider.embed("Spring Boot JWT Authentication");

        assertThat(result).hasSize(4);
        assertThat(result[0]).isCloseTo(0.1f, org.assertj.core.data.Offset.offset(1e-5f));
        assertThat(result[3]).isCloseTo(0.4f, org.assertj.core.data.Offset.offset(1e-5f));
        wireMock.verify(1, postRequestedFor(urlEqualTo("/v1/embeddings")));
    }

    @Test
    @DisplayName("throws EmbeddingException on empty data array")
    void throwsOnEmptyData() {
        wireMock.stubFor(post(urlEqualTo("/v1/embeddings"))
                .willReturn(okJson("""
                        {"data": [], "usage": {"prompt_tokens": 0, "total_tokens": 0}}
                        """)));

        assertThatThrownBy(() -> provider.embed("test"))
                .isInstanceOf(EmbeddingException.class);
    }

    @Test
    @DisplayName("throws on 5xx response from OpenAI")
    void throwsOnServerError() {
        wireMock.stubFor(post(urlEqualTo("/v1/embeddings"))
                .willReturn(serverError()));

        assertThatThrownBy(() -> provider.embed("test"))
                .isInstanceOf(Exception.class);
    }

    @Test
    @DisplayName("reports correct dimensions and modelId from properties")
    void reportsCorrectMetadata() {
        assertThat(provider.dimensions()).isEqualTo(4);
        assertThat(provider.modelId()).isEqualTo("text-embedding-3-small");
    }
}
