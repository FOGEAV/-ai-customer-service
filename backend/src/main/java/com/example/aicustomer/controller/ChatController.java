package com.example.aicustomer.controller;

import com.example.aicustomer.common.Result;
import com.example.aicustomer.model.dto.SessionDTO;
import com.example.aicustomer.model.entity.ChatMessage;
import com.example.aicustomer.service.agent.AgentEngine;
import com.example.aicustomer.service.chat.ChatService;
import com.example.aicustomer.service.skill.SkillContext;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;
    private final AgentEngine agentEngine;
    private final ExecutorService executorService = Executors.newCachedThreadPool();

    @PostMapping("/session")
    public Result<String> createSession() {
        return Result.success(chatService.createSession());
    }

    @GetMapping("/sessions")
    public Result<List<SessionDTO>> getSessions() {
        return Result.success(chatService.getSessions());
    }

    @DeleteMapping("/session/{sessionId}")
    public Result<Void> deleteSession(@PathVariable String sessionId) {
        chatService.deleteSession(sessionId);
        return Result.success(null);
    }

    @PostMapping("/send")
    public Result<ChatResponse> sendMessage(@RequestBody ChatRequest request) {
        String response = chatService.sendMessage(request.getSessionId(), request.getMessage());
        return Result.success(new ChatResponse(response));
    }

    @GetMapping("/stream")
    public SseEmitter streamChat(@RequestParam String message,
                                  @RequestParam String sessionId) {
        SseEmitter emitter = new SseEmitter(60000L);

        executorService.execute(() -> {
            try {
                // 1. 获取历史
                List<SkillContext.ChatMessage> history = getHistoryForStream(sessionId);

                // 2. 保存用户消息
                chatService.saveMessage(sessionId, "USER", message);

                // 3. 通过 Agent 引擎处理
                AgentEngine.AgentResponse agentResponse = agentEngine.process(message, sessionId, history);
                String fullResponse = agentResponse.getResponse();

                log.info("Agent used skill: {}", agentResponse.getSkillName());

                // 4. 流式发送响应（模拟逐字输出）
                for (int i = 0; i < fullResponse.length(); i++) {
                    try {
                        emitter.send(SseEmitter.event()
                                .data(String.valueOf(fullResponse.charAt(i)), MediaType.TEXT_PLAIN));

                        // 模拟打字延迟
                        if (i % 3 == 0) {
                            Thread.sleep(30);
                        }
                    } catch (IOException e) {
                        log.error("Failed to send SSE event", e);
                        break;
                    }
                }

                // 5. 保存助手回复
                chatService.saveMessage(sessionId, "ASSISTANT", fullResponse);

                // 6. 发送完成信号
                emitter.send(SseEmitter.event()
                        .data("[DONE]")
                        .name("complete"));
                emitter.complete();

            } catch (Exception e) {
                log.error("Stream chat error", e);
                emitter.completeWithError(e);
            }
        });

        return emitter;
    }

    @GetMapping("/history")
    public Result<List<ChatMessage>> getHistory(@RequestParam String sessionId) {
        return Result.success(chatService.getChatHistory(sessionId));
    }

    private List<SkillContext.ChatMessage> getHistoryForStream(String sessionId) {
        return chatService.getChatHistory(sessionId).stream()
                .map(msg -> {
                    SkillContext.ChatMessage skillMsg = new SkillContext.ChatMessage();
                    skillMsg.setRole(msg.getRole().toLowerCase());
                    skillMsg.setContent(msg.getContent());
                    return skillMsg;
                })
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
