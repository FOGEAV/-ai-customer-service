package com.example.aicustomer.service.chat;

import com.example.aicustomer.config.AppConfig;
import com.example.aicustomer.model.dto.SessionDTO;
import com.example.aicustomer.model.entity.ChatMessage;
import com.example.aicustomer.repository.ChatMessageRepository;
import com.example.aicustomer.service.agent.AgentEngine;
import com.example.aicustomer.service.llm.LlmService;
import com.example.aicustomer.service.skill.SkillContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    private final AgentEngine agentEngine;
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
        List<SkillContext.ChatMessage> history = getHistory(sessionId);

        // 3. 通过 Agent 引擎处理
        AgentEngine.AgentResponse agentResponse = agentEngine.process(userMessage, sessionId, history);
        String response = agentResponse.getResponse();

        log.info("Agent used skill: {}", agentResponse.getSkillName());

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

    /**
     * 获取会话列表
     */
    public List<SessionDTO> getSessions() {
        List<String> sessionIds = chatMessageRepository.findDistinctSessionIds();
        return sessionIds.stream().map(sessionId -> {
            SessionDTO dto = new SessionDTO();
            dto.setSessionId(sessionId);

            // 获取最后一条用户消息作为标题
            List<ChatMessage> userMessages = chatMessageRepository.findUserMessagesBySessionId(sessionId);
            if (!userMessages.isEmpty()) {
                ChatMessage lastMsg = userMessages.get(0);
                dto.setLastMessage(lastMsg.getContent());
                dto.setLastMessageTime(lastMsg.getCreatedAt());
            }

            // 获取消息数量
            List<ChatMessage> allMessages = chatMessageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId);
            dto.setMessageCount(allMessages.size());

            return dto;
        }).collect(Collectors.toList());
    }

    /**
     * 删除会话
     */
    public void deleteSession(String sessionId) {
        List<ChatMessage> messages = chatMessageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId);
        chatMessageRepository.deleteAll(messages);
    }

    private List<SkillContext.ChatMessage> getHistory(String sessionId) {
        int maxHistory = appConfig.getChat().getMaxHistory();
        List<ChatMessage> messages = chatMessageRepository
                .findBySessionIdOrderByCreatedAtDesc(sessionId, PageRequest.of(0, maxHistory));

        List<SkillContext.ChatMessage> history = new ArrayList<>();
        for (int i = messages.size() - 1; i >= 0; i--) {
            ChatMessage msg = messages.get(i);
            SkillContext.ChatMessage skillMsg = new SkillContext.ChatMessage();
            skillMsg.setRole(msg.getRole().toLowerCase());
            skillMsg.setContent(msg.getContent());
            history.add(skillMsg);
        }
        return history;
    }

    public void saveMessage(String sessionId, String role, String content) {
        ChatMessage message = new ChatMessage();
        message.setSessionId(sessionId);
        message.setRole(role);
        message.setContent(content);
        chatMessageRepository.save(message);
    }
}
