package com.example.aicustomer.service.knowledge;

import com.example.aicustomer.model.entity.LlmProvider;
import com.example.aicustomer.repository.LlmProviderRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Embedding 服务
 * 使用 OpenAI 兼容接口生成文本向量
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmbeddingService {

    private final LlmProviderRepository providerRepository;
    private final ObjectMapper objectMapper;
    private HttpClient httpClient;
    private String apiKey;
    private String baseUrl;
    private String model;

    @PostConstruct
    public void init() {
        httpClient = HttpClient.newHttpClient();
        loadEmbeddingConfig();
    }

    private void loadEmbeddingConfig() {
        // 默认使用第一个供应商的配置
        providerRepository.findAll().stream().findFirst().ifPresent(provider -> {
            this.apiKey = provider.getApiKey();
            this.baseUrl = provider.getBaseUrl();
            // 使用 text-embedding 模型
            this.model = "text-embedding-ada-002";
            log.info("Loaded embedding config from provider: {}", provider.getName());
        });
    }

    /**
     * 生成单个文本的向量
     */
    public List<Float> embed(String text) {
        List<Float> embedding = embedBatch(List.of(text));
        return embedding.isEmpty() ? List.of() : embedding;
    }

    /**
     * 批量生成向量
     */
    public List<Float> embedBatch(List<String> texts) {
        try {
            Map<String, Object> request = Map.of(
                    "model", model,
                    "input", texts
            );

            String json = objectMapper.writeValueAsString(request);
            String url = baseUrl.endsWith("/") ? baseUrl + "embeddings" : baseUrl + "/embeddings";

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                log.error("Embedding API error: {}", response.body());
                return generateRandomEmbedding(1536);
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode data = root.get("data");

            if (data != null && data.isArray() && !data.isEmpty()) {
                JsonNode embedding = data.get(0).get("embedding");
                List<Float> vector = new ArrayList<>();
                for (JsonNode value : embedding) {
                    vector.add(value.floatValue());
                }
                return vector;
            }

            return generateRandomEmbedding(1536);
        } catch (Exception e) {
            log.error("Failed to generate embedding", e);
            return generateRandomEmbedding(1536);
        }
    }

    /**
     * 获取向量维度
     */
    public int getDimension() {
        return 1536; // ada-002 默认维度
    }

    /**
     * 生成随机向量（降级方案）
     */
    private List<Float> generateRandomEmbedding(int dimension) {
        log.warn("Using random embedding as fallback");
        List<Float> vector = new ArrayList<>();
        for (int i = 0; i < dimension; i++) {
            vector.add((float) (Math.random() * 2 - 1));
        }
        return vector;
    }
}
