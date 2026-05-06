package com.example.aicustomer.service.mcp.tools;

import com.example.aicustomer.service.llm.LlmService;
import com.example.aicustomer.service.mcp.McpParam;
import com.example.aicustomer.service.mcp.McpTool;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Map;

/**
 * MCP 工具 - 闲聊对话
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChitchatTool {

    private final LlmService llmService;

    @McpTool(name = "chitchat", description = "闲聊对话，与用户进行自然语言交流")
    public Map<String, Object> chat(
            @McpParam(name = "message", description = "用户消息") String message) {
        log.info("MCP tool call: chitchat, message={}", message);

        try {
            String response = llmService.chat(message, new ArrayList<>());
            return Map.of(
                    "success", true,
                    "message", message,
                    "response", response
            );
        } catch (Exception e) {
            log.error("Chitchat tool error", e);
            return Map.of(
                    "success", false,
                    "message", message,
                    "error", "对话服务暂时不可用: " + e.getMessage()
            );
        }
    }
}
