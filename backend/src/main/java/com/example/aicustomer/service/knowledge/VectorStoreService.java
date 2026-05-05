package com.example.aicustomer.service.knowledge;

import com.example.aicustomer.config.AppConfig;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 向量存储服务
 * 使用 Qdrant REST API 进行向量存储和检索
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VectorStoreService {

    private final EmbeddingService embeddingService;
    private final AppConfig appConfig;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private HttpClient httpClient;

    private static final String QDRANT_URL = "http://localhost:6333";

    @jakarta.annotation.PostConstruct
    public void init() {
        httpClient = HttpClient.newHttpClient();
        ensureCollectionExists();
    }

    /**
     * 确保集合存在
     */
    private void ensureCollectionExists() {
        String collectionName = getCollectionName();
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(QDRANT_URL + "/collections/" + collectionName))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                log.info("Collection {} exists", collectionName);
            } else {
                createCollection(collectionName);
            }
        } catch (Exception e) {
            log.error("Failed to check collection", e);
            createCollection(collectionName);
        }
    }

    private void createCollection(String collectionName) {
        try {
            String body = """
                {
                    "vectors": {
                        "size": 1536,
                        "distance": "Cosine"
                    }
                }
                """;

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(QDRANT_URL + "/collections/" + collectionName))
                    .header("Content-Type", "application/json")
                    .PUT(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            log.info("Created collection {}: {}", collectionName, response.statusCode());
        } catch (Exception e) {
            log.error("Failed to create collection", e);
        }
    }

    /**
     * 存储向量
     */
    public void storeVectors(Long documentId, List<DocumentProcessor.TextChunk> chunks) {
        String collectionName = getCollectionName();
        log.info("Storing {} vectors for document {}", chunks.size(), documentId);

        try {
            List<Map<String, Object>> points = new ArrayList<>();

            for (DocumentProcessor.TextChunk chunk : chunks) {
                List<Float> vector = embeddingService.embed(chunk.getContent());
                UUID pointId = UUID.randomUUID();

                Map<String, Object> point = new HashMap<>();
                point.put("id", pointId.toString());

                // 将 Float 转换为 Double
                List<Double> doubleVector = vector.stream()
                        .map(Float::doubleValue)
                        .collect(Collectors.toList());
                point.put("vector", doubleVector);

                Map<String, Object> payload = new HashMap<>();
                payload.put("document_id", documentId);
                payload.put("chunk_index", chunk.getIndex());
                payload.put("content", chunk.getContent());
                payload.put("source", chunk.getSource());
                point.put("payload", payload);

                points.add(point);
            }

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("points", points);

            String json = objectMapper.writeValueAsString(requestBody);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(QDRANT_URL + "/collections/" + collectionName + "/points"))
                    .header("Content-Type", "application/json")
                    .PUT(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            log.info("Stored {} vectors: {}", points.size(), response.statusCode());
        } catch (Exception e) {
            log.error("Failed to store vectors", e);
            throw new RuntimeException("Failed to store vectors", e);
        }
    }

    /**
     * 向量检索
     */
    public List<VectorSearchResult> search(String query, int topK) {
        List<Float> queryVector = embeddingService.embed(query);
        String collectionName = getCollectionName();

        try {
            // 将 Float 转换为 Double
            List<Double> doubleVector = queryVector.stream()
                    .map(Float::doubleValue)
                    .collect(Collectors.toList());

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("vector", doubleVector);
            requestBody.put("limit", topK);
            requestBody.put("with_payload", true);

            String json = objectMapper.writeValueAsString(requestBody);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(QDRANT_URL + "/collections/" + collectionName + "/points/search"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                log.error("Search failed: {}", response.body());
                return new ArrayList<>();
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode result = root.get("result");

            List<VectorSearchResult> results = new ArrayList<>();
            if (result != null && result.isArray()) {
                for (JsonNode point : result) {
                    results.add(mapToSearchResult(point));
                }
            }

            return results;
        } catch (Exception e) {
            log.error("Failed to search vectors", e);
            return new ArrayList<>();
        }
    }

    /**
     * 删除文档的所有向量
     */
    public void deleteVectors(Long documentId) {
        String collectionName = getCollectionName();
        log.info("Deleting vectors for document: {}", documentId);

        try {
            Map<String, Object> filter = new HashMap<>();
            Map<String, Object> must = new HashMap<>();
            must.put("key", "document_id");
            Map<String, Object> match = new HashMap<>();
            match.put("value", documentId);
            must.put("match", match);
            filter.put("must", List.of(must));

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("filter", filter);

            String json = objectMapper.writeValueAsString(requestBody);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(QDRANT_URL + "/collections/" + collectionName + "/points/delete"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            log.info("Deleted vectors for document {}: {}", documentId, response.statusCode());
        } catch (Exception e) {
            log.error("Failed to delete vectors", e);
        }
    }

    private VectorSearchResult mapToSearchResult(JsonNode point) {
        JsonNode payload = point.get("payload");
        return new VectorSearchResult(
                point.get("id").asText(),
                payload.has("content") ? payload.get("content").asText() : "",
                payload.has("source") ? payload.get("source").asText() : "",
                payload.has("document_id") ? payload.get("document_id").asLong() : 0L,
                payload.has("chunk_index") ? payload.get("chunk_index").asInt() : 0,
                point.has("score") ? point.get("score").asDouble() : 0.0
        );
    }

    private String getCollectionName() {
        return appConfig.getKnowledge().getCollection();
    }

    /**
     * 向量检索结果
     */
    @lombok.Data
    @lombok.AllArgsConstructor
    public static class VectorSearchResult {
        private String id;
        private String content;
        private String source;
        private Long documentId;
        private Integer chunkIndex;
        private Double score;
    }
}
