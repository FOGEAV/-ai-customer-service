package com.example.aicustomer.service.llm;

import java.util.List;

public interface LlmService {

    /**
     * 普通对话（非流式）
     */
    String chat(String prompt, List<Message> history);

    /**
     * 流式对话
     */
    void chatStream(String prompt, List<Message> history, StreamCallback callback);

    /**
     * 获取模型名称
     */
    String getModelName();

    /**
     * 消息类
     */
    record Message(String role, String content) {}

    /**
     * 流式回调接口
     */
    interface StreamCallback {
        void onToken(String token);
        void onComplete(String fullResponse);
        void onError(Throwable error);
    }
}
