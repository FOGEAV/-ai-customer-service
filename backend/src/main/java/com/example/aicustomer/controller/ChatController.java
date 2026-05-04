package com.example.aicustomer.controller;

import com.example.aicustomer.common.Result;
import com.example.aicustomer.model.entity.ChatMessage;
import com.example.aicustomer.service.chat.ChatService;
import com.example.aicustomer.service.llm.LlmService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;
    private final LlmService llmService;
    private final ExecutorService executorService = Executors.newCachedThreadPool();

    @PostMapping("/session")
    public Result<String> createSession() {
        return Result.success(chatService.createSession());
    }

    @PostMapping("/send")
    public Result<ChatResponse> sendMessage(@RequestBody ChatRequest request) {
        String response = chatService.sendMessage(request.getSessionId(), request.getMessage());
        return Result.success(new ChatResponse(response));
    }

    @GetMapping("/stream")
    public SseEmitter streamChat(@RequestParam String message,
                                  @RequestParam String sessionId) {
        SseEmitter emitter = new SseEmitter(60000L); // 60秒超时

        executorService.execute(() -> {
            try {
                // 1. 保存用户消息
                chatService.sendMessage(sessionId, message);

                // 2. 获取历史
                List<LlmService.Message> history = getHistoryForStream(sessionId);

                // 3. 流式调用
                llmService.chatStream(message, history, new LlmService.StreamCallback() {
                    @Override
                    public void onToken(String token) {
                        try {
                            emitter.send(SseEmitter.event()
                                    .data(token, MediaType.TEXT_PLAIN));
                        } catch (IOException e) {
                            emitter.completeWithError(e);
                        }
                    }

                    @Override
                    public void onComplete(String fullResponse) {
                        try {
                            emitter.send(SseEmitter.event()
                                    .data("[DONE]")
                                    .name("complete"));
                            emitter.complete();
                        } catch (IOException e) {
                            emitter.completeWithError(e);
                        }
                    }

                    @Override
                    public void onError(Throwable error) {
                        emitter.completeWithError(error);
                    }
                });
            } catch (Exception e) {
                emitter.completeWithError(e);
            }
        });

        return emitter;
    }

    @GetMapping("/history")
    public Result<List<ChatMessage>> getHistory(@RequestParam String sessionId) {
        return Result.success(chatService.getChatHistory(sessionId));
    }

    private List<LlmService.Message> getHistoryForStream(String sessionId) {
        return chatService.getChatHistory(sessionId).stream()
                .map(msg -> new LlmService.Message(
                        msg.getRole().toLowerCase(),
                        msg.getContent()
                ))
                .toList();
    }

    @Data
    public static class ChatRequest {
        private String sessionId;
        private String message;
    }

    @Data
    @lombok.AllArgsConstructor
    public static class ChatResponse {
        private String message;
    }
}
