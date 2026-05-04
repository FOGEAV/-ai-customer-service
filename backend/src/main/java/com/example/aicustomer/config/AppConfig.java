package com.example.aicustomer.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "app")
public class AppConfig {
    private ChatConfig chat = new ChatConfig();
    private KnowledgeConfig knowledge = new KnowledgeConfig();

    @Data
    public static class ChatConfig {
        private int maxHistory = 10;
        private int maxTokens = 2000;
    }

    @Data
    public static class KnowledgeConfig {
        private int chunkSize = 500;
        private int chunkOverlap = 50;
        private int topK = 5;
        private String collection = "knowledge_chunks";
    }
}
