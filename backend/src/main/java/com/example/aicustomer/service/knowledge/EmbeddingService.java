package com.example.aicustomer.service.knowledge;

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
 * 使用本地 BGE 模型生成文本向量
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmbeddingService {

    private final ObjectMapper objectMapper;
    private HttpClient httpClient;

    private static final String EMBEDDING_SERVER_URL = "http://localhost:5001";
    private static final int VECTOR_DIMENSION = 512; // bge-small-zh-v1.5 输出维度

    @PostConstruct
    public void init() {
        httpClient = HttpClient.newHttpClient();
        log.info("EmbeddingService initialized, using server: {}", EMBEDDING_SERVER_URL);
    }

    /**
     * 生成单个文本的向量
     */
    public List<Float> embed(String text) {
        List<List<Float>> embeddings = embedBatch(List.of(text));
        return embeddings.isEmpty() ? generateRandomEmbedding(VECTOR_DIMENSION) : embeddings.get(0);
    }

    /**
     * 批量生成向量
     */
    public List<List<Float>> embedBatch(List<String> texts) {
        try {
            Map<String, Object> request = Map.of("input", texts);
            String json = objectMapper.writeValueAsString(request);

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(EMBEDDING_SERVER_URL + "/embed"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                log.error("Embedding server error: {}", response.body());
                return List.of(generateRandomEmbedding(VECTOR_DIMENSION));
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode data = root.get("data");

            List<List<Float>> results = new ArrayList<>();
            if (data != null && data.isArray()) {
                for (JsonNode item : data) {
                    JsonNode embedding = item.get("embedding");
                    List<Float> vector = new ArrayList<>();
                    for (JsonNode value : embedding) {
                        vector.add(value.floatValue());
                    }
                    results.add(vector);
                }
            }

            return results;
        } catch (Exception e) {
            log.error("Failed to generate embedding", e);
            return List.of(generateRandomEmbedding(VECTOR_DIMENSION));
        }
    }

    /**
     * 获取向量维度
     */
    public int getDimension() {
        return VECTOR_DIMENSION;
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
