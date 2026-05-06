package com.example.aicustomer.service.mcp.tools;

import com.example.aicustomer.service.knowledge.RagService;
import com.example.aicustomer.service.mcp.McpParam;
import com.example.aicustomer.service.mcp.McpTool;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * MCP 工具 - 知识库搜索
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class KnowledgeSearchTool {

    private final RagService ragService;

    @McpTool(name = "search_knowledge", description = "搜索知识库，检索相关文档内容")
    public Map<String, Object> searchKnowledge(
            @McpParam(name = "query", description = "搜索查询内容") String query,
            @McpParam(name = "topK", description = "返回结果数量", required = false) Integer topK) {
        log.info("MCP tool call: search_knowledge, query={}, topK={}", query, topK);

        int limit = (topK != null && topK > 0) ? topK : 5;
        List<RagService.SearchResult> results = ragService.search(query, limit);

        List<Map<String, Object>> items = results.stream()
                .map(r -> Map.<String, Object>of(
                        "content", r.getContent(),
                        "source", r.getSource() != null ? r.getSource() : "",
                        "score", r.getScore() != null ? r.getScore() : 0.0
                ))
                .collect(Collectors.toList());

        return Map.of(
                "success", true,
                "query", query,
                "totalResults", items.size(),
                "results", items
        );
    }
}
