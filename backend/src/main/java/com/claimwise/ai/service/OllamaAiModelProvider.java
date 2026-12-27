package com.claimwise.ai.service;

import com.claimwise.ai.config.AiProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

@Component
public class OllamaAiModelProvider implements AiModelProvider {

    private static final Logger log = LoggerFactory.getLogger(OllamaAiModelProvider.class);

    private final AiProperties properties;
    private final ObjectMapper objectMapper;
    private final RestClient healthClient;
    private final RestClient inferenceClient;

    public OllamaAiModelProvider(AiProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.healthClient = buildClient(properties.ollamaBaseUrl(), Duration.ofSeconds(3));
        this.inferenceClient = buildClient(properties.ollamaBaseUrl(), Duration.ofSeconds(Math.max(5, properties.timeoutSeconds())));
    }

    private RestClient buildClient(String baseUrl, Duration timeout) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(timeout);
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    @Override
    public String providerName() {
        return "ollama";
    }

    @Override
    public String chatModel() {
        return properties.chatModel();
    }

    @Override
    public String embeddingModel() {
        return properties.embeddingModel();
    }

    @Override
    public boolean isAvailable() {
        if (!properties.enabled()) {
            return false;
        }
        try {
            String body = healthClient.get()
                    .uri("/api/tags")
                    .retrieve()
                    .body(String.class);
            return body != null && body.contains("models");
        } catch (Exception ex) {
            return false;
        }
    }

    @Override
    public ProviderResult generateInvestigationJson(String systemPrompt, String userPrompt) {
        if (!properties.enabled()) {
            return ProviderResult.unavailable("AI investigation is disabled in server configuration.");
        }
        Map<String, Object> payload = Map.of(
                "model", properties.chatModel(),
                "stream", false,
                "format", "json",
                "options", Map.of("temperature", 0.1),
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)
                )
        );
        try {
            String responseBody = inferenceClient.post()
                    .uri("/api/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(String.class);
            if (responseBody == null || responseBody.isBlank()) {
                return ProviderResult.failure("Ollama returned an empty response.");
            }
            JsonNode root = objectMapper.readTree(responseBody);
            String content = root.path("message").path("content").asText("");
            if (content.isBlank()) {
                return ProviderResult.failure("Ollama response did not contain message content.");
            }
            return ProviderResult.ok(content);
        } catch (ResourceAccessException ex) {
            log.warn("Ollama unreachable at {}: {}", properties.ollamaBaseUrl(), ex.getMessage());
            return ProviderResult.unavailable(
                    "Ollama is unavailable at " + properties.ollamaBaseUrl()
                            + ". Start Ollama and ensure model '" + properties.chatModel() + "' is pulled.");
        } catch (Exception ex) {
            log.warn("Ollama chat invocation failed: {}", ex.getMessage());
            return ProviderResult.failure("AI model request failed: " + ex.getMessage());
        }
    }

    @Override
    public EmbeddingResult generateEmbedding(String text) {
        if (!properties.enabled()) {
            return EmbeddingResult.failure("AI embeddings are disabled.");
        }
        Map<String, Object> payload = Map.of(
                "model", properties.embeddingModel(),
                "prompt", text
        );
        try {
            String responseBody = inferenceClient.post()
                    .uri("/api/embeddings")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(String.class);
            if (responseBody == null || responseBody.isBlank()) {
                return EmbeddingResult.failure("Empty embedding response from Ollama.");
            }
            JsonNode vectorNode = objectMapper.readTree(responseBody).path("embedding");
            if (!vectorNode.isArray() || vectorNode.isEmpty()) {
                return EmbeddingResult.failure("Ollama did not return an embedding vector for model '"
                        + properties.embeddingModel() + "'.");
            }
            float[] vector = new float[vectorNode.size()];
            for (int i = 0; i < vectorNode.size(); i++) {
                vector[i] = (float) vectorNode.get(i).asDouble();
            }
            return EmbeddingResult.ok(vector);
        } catch (Exception ex) {
            log.debug("Ollama embedding generation skipped/failed: {}", ex.getMessage());
            return EmbeddingResult.failure("Embedding generation unavailable: " + ex.getMessage());
        }
    }
}
