package com.example.aicustomer.service.mcp;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * MCP Server - 实现 Model Context Protocol
 * 支持工具暴露和调用
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class McpServer {

    private final McpToolRegistry toolRegistry;
    private final ObjectMapper objectMapper;

    /**
     * 处理 MCP 请求
     */
    public McpResponse handleRequest(McpRequest request) {
        String method = request.getMethod();

        return switch (method) {
            case "initialize" -> handleInitialize(request);
            case "tools/list" -> handleListTools(request);
            case "tools/call" -> handleCallTool(request);
            default -> McpResponse.error(request.getId(), -32601, "Method not found: " + method);
        };
    }

    /**
     * 初始化请求
     */
    private McpResponse handleInitialize(McpRequest request) {
        Map<String, Object> result = new HashMap<>();
        result.put("protocolVersion", "2024-11-05");
        result.put("capabilities", Map.of("tools", Map.of()));
        result.put("serverInfo", Map.of(
                "name", "ai-customer-service",
                "version", "1.0.0"
        ));
        return McpResponse.success(request.getId(), result);
    }

    /**
     * 列出所有工具
     */
    private McpResponse handleListTools(McpRequest request) {
        List<Map<String, Object>> tools = new ArrayList<>();

        for (McpToolRegistry.ToolDefinition tool : toolRegistry.getAllTools()) {
            Map<String, Object> toolInfo = new HashMap<>();
            toolInfo.put("name", tool.getName());
            toolInfo.put("description", tool.getDescription());

            // 构建参数 schema
            Map<String, Object> inputSchema = new HashMap<>();
            inputSchema.put("type", "object");

            Map<String, Object> properties = new HashMap<>();
            List<String> required = new ArrayList<>();

            for (McpToolRegistry.ParameterDefinition param : tool.getParameters()) {
                Map<String, Object> paramInfo = new HashMap<>();
                paramInfo.put("type", getTypeName(param.getType()));
                paramInfo.put("description", param.getDescription());
                properties.put(param.getName(), paramInfo);

                if (param.isRequired()) {
                    required.add(param.getName());
                }
            }

            inputSchema.put("properties", properties);
            if (!required.isEmpty()) {
                inputSchema.put("required", required);
            }

            toolInfo.put("inputSchema", inputSchema);
            tools.add(toolInfo);
        }

        return McpResponse.success(request.getId(), Map.of("tools", tools));
    }

    /**
     * 调用工具
     */
    private McpResponse handleCallTool(McpRequest request) {
        try {
            Map<String, Object> params = request.getParams();
            String toolName = (String) params.get("name");
            Map<String, Object> args = (Map<String, Object>) params.get("arguments");

            Object result = toolRegistry.executeTool(toolName, args);

            Map<String, Object> response = new HashMap<>();
            response.put("content", List.of(Map.of(
                    "type", "text",
                    "text", objectMapper.writeValueAsString(result)
            )));

            return McpResponse.success(request.getId(), response);
        } catch (Exception e) {
            log.error("Failed to call tool", e);
            return McpResponse.error(request.getId(), -32000, e.getMessage());
        }
    }

    private String getTypeName(Class<?> type) {
        if (type == String.class) return "string";
        if (type == Long.class || type == long.class || type == Integer.class || type == int.class) return "integer";
        if (type == Double.class || type == double.class || type == Float.class || type == float.class) return "number";
        if (type == Boolean.class || type == boolean.class) return "boolean";
        return "string";
    }

    /**
     * MCP 请求
     */
    @lombok.Data
    public static class McpRequest {
        private String jsonrpc = "2.0";
        private Object id;
        private String method;
        private Map<String, Object> params;
    }

    /**
     * MCP 响应
     */
    @lombok.Data
    @lombok.AllArgsConstructor
    public static class McpResponse {
        private String jsonrpc = "2.0";
        private Object id;
        private Object result;
        private Map<String, Object> error;

        public static McpResponse success(Object id, Object result) {
            return new McpResponse("2.0", id, result, null);
        }

        public static McpResponse error(Object id, int code, String message) {
            return new McpResponse("2.0", id, null, Map.of("code", code, "message", message));
        }
    }
}
