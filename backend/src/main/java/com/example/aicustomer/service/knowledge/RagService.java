package com.example.aicustomer.service.knowledge;

import com.example.aicustomer.config.AppConfig;
import com.example.aicustomer.service.llm.LlmService;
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
    private final LlmService llmService;
    private final AppConfig appConfig;

    /**
     * RAG 检索 + 生成回答
     */
    public String query(String question) {
        // 1. 检索相关文档
        List<SearchResult> results = search(question, appConfig.getKnowledge().getTopK());
        log.info("RAG search found {} results for question: {}", results.size(), question);

        if (results.isEmpty()) {
            log.warn("No results found in knowledge base");
            return "抱歉，知识库中没有找到相关信息。";
        }

        // 2. 构建上下文
        String context = results.stream()
                .map(SearchResult::getContent)
                .collect(Collectors.joining("\n\n"));
        log.info("RAG context length: {}", context.length());

        // 3. 构建 Prompt
        String prompt = buildPrompt(question, context);

        // 4. 调用 LLM 生成回答
        String answer = llmService.chat(prompt, new ArrayList<>());

        return answer;
    }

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

        // 2. 关键词检索（简化实现）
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

        int k = 60;
        Map<String, Double> scoreMap = new HashMap<>();
        Map<String, SearchResult> resultMap = new HashMap<>();

        for (int i = 0; i < list1.size(); i++) {
            SearchResult result = list1.get(i);
            String id = result.getId();
            double rrfScore = 1.0 / (k + i + 1);
            scoreMap.merge(id, rrfScore, Double::sum);
            resultMap.putIfAbsent(id, result);
        }

        for (int i = 0; i < list2.size(); i++) {
            SearchResult result = list2.get(i);
            String id = result.getId();
            double rrfScore = 1.0 / (k + i + 1);
            scoreMap.merge(id, rrfScore, Double::sum);
            resultMap.putIfAbsent(id, result);
        }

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

    private String buildPrompt(String question, String context) {
        return "你是一个智能客服助手。请根据以下知识库内容回答用户的问题。\n\n" +
                "## 知识库内容\n\n" +
                context + "\n\n" +
                "## 用户问题\n\n" +
                question + "\n\n" +
                "## 回答要求\n\n" +
                "1. 只根据知识库内容回答，不要编造信息\n" +
                "2. 如果知识库中没有相关信息，请如实告知\n" +
                "3. 回答要简洁、专业、有帮助\n";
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
