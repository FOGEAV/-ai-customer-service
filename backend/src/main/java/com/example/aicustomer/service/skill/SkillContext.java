package com.example.aicustomer.service.skill;

import lombok.Data;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 技能执行上下文
 */
@Data
public class SkillContext {
    /**
     * 用户输入
     */
    private String input;

    /**
     * 会话 ID
     */
    private String sessionId;

    /**
     * 对话历史
     */
    private List<ChatMessage> history;

    /**
     * 额外参数
     */
    private Map<String, Object> params = new HashMap<>();

    /**
     * 获取参数
     */
    public Object getParam(String key) {
        return params.get(key);
    }

    /**
     * 设置参数
     */
    public void setParam(String key, Object value) {
        params.put(key, value);
    }

    /**
     * 对话消息
     */
    @Data
    public static class ChatMessage {
        private String role;
        private String content;
    }
}
