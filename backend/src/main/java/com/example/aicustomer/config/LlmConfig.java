package com.example.aicustomer.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

@Data
@Configuration
@ConfigurationProperties(prefix = "llm")
public class LlmConfig {
    private String provider = "mimo";
    private Map<String, LlmProviderConfig> providers = new HashMap<>();

    @Data
    public static class LlmProviderConfig {
        private String apiKey;
        private String model;
        private String baseUrl;
    }
}
