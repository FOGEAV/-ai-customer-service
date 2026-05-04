package com.example.aicustomer.service.chat;

import com.example.aicustomer.config.AppConfig;
import com.example.aicustomer.model.entity.ChatMessage;
import com.example.aicustomer.repository.ChatMessageRepository;
import com.example.aicustomer.service.llm.LlmService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    private final LlmService llmService;
    private final ChatMessageRepository chatMessageRepository;
    private final AppConfig appConfig;

    /**
     * 创建新会话
     */
    public String createSession() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 发送消息并获取回复
     */
    public String sendMessage(String sessionId, String userMessage) {
        // 1. 保存用户消息
        saveMessage(sessionId, "USER", userMessage);

        // 2. 获取历史消息
        List<LlmService.Message> history = getHistory(sessionId);

        // 3. 调用 LLM
        String response = llmService.chat(userMessage, history);

        // 4. 保存助手回复
        saveMessage(sessionId, "ASSISTANT", response);

        return response;
    }

    /**
     * 获取历史消息
     */
    public List<ChatMessage> getChatHistory(String sessionId) {
        return chatMessageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId);
    }

    private List<LlmService.Message> getHistory(String sessionId) {
        int maxHistory = appConfig.getChat().getMaxHistory();
        List<ChatMessage> messages = chatMessageRepository
                .findBySessionIdOrderByCreatedAtDesc(sessionId, PageRequest.of(0, maxHistory));

        List<LlmService.Message> history = new ArrayList<>();
        for (int i = messages.size() - 1; i >= 0; i--) {
            ChatMessage msg = messages.get(i);
            history.add(new LlmService.Message(
                    msg.getRole().toLowerCase(),
                    msg.getContent()
            ));
        }
        return history;
    }

    private void saveMessage(String sessionId, String role, String content) {
        ChatMessage message = new ChatMessage();
        message.setSessionId(sessionId);
        message.setRole(role);
        message.setContent(content);
        chatMessageRepository.save(message);
    }
}
