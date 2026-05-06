package com.example.aicustomer.controller;

import com.example.aicustomer.service.mcp.McpServer;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * MCP 协议端点
 * 支持 SSE 流式通信和 HTTP JSON-RPC 两种方式
 */
@Slf4j
@RestController
@RequestMapping("/mcp")
@RequiredArgsConstructor
public class McpController {

    private final McpServer mcpServer;
    private final ObjectMapper objectMapper;
    private final ExecutorService executorService = Executors.newCachedThreadPool();

    /** SSE 会话管理 */
    private final Map<String, SseEmitter> sessions = new ConcurrentHashMap<>();

    /** SSE 会话超时时间 (ms) */
    private static final long SSE_TIMEOUT = 30 * 60 * 1000L; // 30 分钟

    /**
     * SSE 端点 - 客户端建立流式连接
     * 建立连接后，服务端发送 endpoint 事件告知客户端消息发送地址
     */
    @GetMapping(value = "/sse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter sseEndpoint() {
        String sessionId = UUID.randomUUID().toString();
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT);

        sessions.put(sessionId, emitter);

        // 注册超时和完成回调
        emitter.onTimeout(() -> {
            log.info("SSE session timeout: {}", sessionId);
            sessions.remove(sessionId);
        });
        emitter.onCompletion(() -> {
            log.info("SSE session completed: {}", sessionId);
            sessions.remove(sessionId);
        });
        emitter.onError(e -> {
            log.warn("SSE session error: {}", sessionId, e);
            sessions.remove(sessionId);
        });

        // 发送 endpoint 事件，告知客户端消息发送地址
        executorService.execute(() -> {
            try {
                String endpoint = "/mcp/message?sessionId=" + sessionId;
                emitter.send(SseEmitter.event()
                        .name("endpoint")
                        .data(endpoint));
                log.info("MCP SSE session established: {}", sessionId);
            } catch (IOException e) {
                log.error("Failed to send endpoint event", e);
                sessions.remove(sessionId);
                emitter.completeWithError(e);
            }
        });

        return emitter;
    }

    /**
     * 消息端点 - 客户端通过此端点发送 JSON-RPC 请求
     * 请求处理结果通过 SSE 连接返回给客户端
     */
    @PostMapping(value = "/message", produces = MediaType.APPLICATION_JSON_VALUE)
    public void handleMessage(
            @RequestParam String sessionId,
            @RequestBody McpServer.McpRequest request) {

        SseEmitter emitter = sessions.get(sessionId);
        if (emitter == null) {
            log.warn("No SSE session found for sessionId: {}", sessionId);
            return;
        }

        executorService.execute(() -> {
            try {
                McpServer.McpResponse response = mcpServer.handleRequest(request);

                // 通知类型不返回响应
                if (response == null) {
                    return;
                }

                String json = objectMapper.writeValueAsString(response);
                emitter.send(SseEmitter.event()
                        .name("message")
                        .data(json, MediaType.APPLICATION_JSON));
            } catch (Exception e) {
                log.error("Failed to handle MCP message", e);
                try {
                    McpServer.McpResponse errorResponse = McpServer.McpResponse.error(
                            request.getId(), -32603, "Internal error: " + e.getMessage());
                    String json = objectMapper.writeValueAsString(errorResponse);
                    emitter.send(SseEmitter.event()
                            .name("message")
                            .data(json, MediaType.APPLICATION_JSON));
                } catch (IOException ex) {
                    log.error("Failed to send error response", ex);
                }
            }
        });
    }

    /**
     * 关闭 SSE 连接
     */
    @DeleteMapping("/sse/{sessionId}")
    public Map<String, Object> closeSession(@PathVariable String sessionId) {
        SseEmitter emitter = sessions.remove(sessionId);
        if (emitter != null) {
            emitter.complete();
            log.info("Closed SSE session: {}", sessionId);
            return Map.of("success", true, "sessionId", sessionId);
        }
        return Map.of("success", false, "message", "Session not found");
    }

    /**
     * 获取活跃会话信息
     */
    @GetMapping("/sessions")
    public Map<String, Object> getSessions() {
        return Map.of(
                "activeSessions", sessions.size(),
                "sessionIds", sessions.keySet()
        );
    }

    /**
     * HTTP 端点 - 简单的请求/响应模式（不需要 SSE）
     */
    @PostMapping("/jsonrpc")
    public McpServer.McpResponse jsonRpcEndpoint(@RequestBody McpServer.McpRequest request) {
        return mcpServer.handleRequest(request);
    }
}
