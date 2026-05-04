package com.example.aicustomer.model.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "llm_provider")
public class LlmProvider {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50, unique = true)
    private String name;  // mimo, deepseek, qwen, openai...

    @Column(nullable = false, length = 100)
    private String displayName;  // Mimo, DeepSeek, 通义千问...

    @Column(length = 500)
    private String baseUrl;

    @Column(length = 200)
    private String apiKey;

    @Column(length = 100)
    private String model;

    @Column(name = "is_default")
    private Boolean isDefault;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
