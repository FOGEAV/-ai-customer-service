package com.example.aicustomer.controller;

import com.example.aicustomer.service.mcp.McpServer;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * MCP 协议端点
 * 支持 SSE 和 HTTP 两种通信方式
 */
@RestController
@RequestMapping("/mcp")
@RequiredArgsConstructor
public class McpController {

    private final McpServer mcpServer;
    private final ExecutorService executorService = Executors.newCachedThreadPool();

    /**
     * SSE 端点 - 用于流式通信
     */
    @GetMapping(value = "/sse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter sseEndpoint() {
        SseEmitter emitter = new SseEmitter(0L); // 不超时

        executorService.execute(() -> {
            try {
                // 发送初始化消息
                emitter.send(SseEmitter.event()
                        .data("{\"jsonrpc\":\"2.0\",\"method\":\"initialized\"}")
                        .name("message"));
            } catch (IOException e) {
                emitter.completeWithError(e);
            }
        });

        return emitter;
    }

    /**
     * HTTP 端点 - 用于请求/响应
     */
    @PostMapping("/jsonrpc")
    public McpServer.McpResponse jsonRpcEndpoint(@RequestBody McpServer.McpRequest request) {
        return mcpServer.handleRequest(request);
    }
}
