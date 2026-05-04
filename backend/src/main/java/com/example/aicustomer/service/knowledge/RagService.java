package com.example.aicustomer.service.knowledge;

import com.example.aicustomer.config.AppConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RagService {

    private final VectorStoreService vectorStoreService;
    private final AppConfig appConfig;

    /**
     * RAG 检索 - 向量检索
     */
    public List<SearchResult> search(String query, int topK) {
        List<VectorStoreService.VectorSearchResult> results = vectorStoreService.search(query, topK);

        return results.stream()
                .map(this::mapToSearchResult)
                .collect(Collectors.toList());
    }

    /**
     * 混合检索 - 向量 + 关键词 (RRF 算法)
     */
    public List<SearchResult> hybridSearch(String query, int topK) {
        // 1. 向量检索
        List<SearchResult> vectorResults = search(query, topK * 2);

        // 2. 关键词检索（BM25 模拟）
        List<SearchResult> keywordResults = keywordSearch(query, topK * 2);

        // 3. RRF 混合排序
        return reciprocalRankFusion(vectorResults, keywordResults, topK);
    }

    /**
     * 关键词检索（简化实现）
     */
    private List<SearchResult> keywordSearch(String query, int limit) {
        // TODO: 实现真正的 BM25 检索
        log.warn("Keyword search not implemented yet");
        return Collections.emptyList();
    }

    /**
     * RRF (Reciprocal Rank Fusion) 算法
     */
    private List<SearchResult> reciprocalRankFusion(
            List<SearchResult> list1,
            List<SearchResult> list2,
            int topK) {

        int k = 60; // RRF 常量
        Map<String, Double> scoreMap = new HashMap<>();
        Map<String, SearchResult> resultMap = new HashMap<>();

        // 计算第一个列表的分数
        for (int i = 0; i < list1.size(); i++) {
            SearchResult result = list1.get(i);
            String id = result.getId();
            double rrfScore = 1.0 / (k + i + 1);
            scoreMap.merge(id, rrfScore, Double::sum);
            resultMap.putIfAbsent(id, result);
        }

        // 计算第二个列表的分数
        for (int i = 0; i < list2.size(); i++) {
            SearchResult result = list2.get(i);
            String id = result.getId();
            double rrfScore = 1.0 / (k + i + 1);
            scoreMap.merge(id, rrfScore, Double::sum);
            resultMap.putIfAbsent(id, result);
        }

        // 按分数排序，取 topK
        return scoreMap.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .limit(topK)
                .map(entry -> {
                    SearchResult result = resultMap.get(entry.getKey());
                    result.setScore(entry.getValue());
                    return result;
                })
                .collect(Collectors.toList());
    }

    private SearchResult mapToSearchResult(VectorStoreService.VectorSearchResult result) {
        return new SearchResult(
                result.getId(),
                result.getContent(),
                result.getSource(),
                result.getDocumentId(),
                result.getChunkIndex(),
                result.getScore()
        );
    }

    /**
     * 检索结果
     */
    @lombok.Data
    @lombok.AllArgsConstructor
    public static class SearchResult {
        private String id;
        private String content;
        private String source;
        private Long documentId;
        private Integer chunkIndex;
        private Double score;
    }
}
