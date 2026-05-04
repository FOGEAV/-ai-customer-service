package com.example.aicustomer.model.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "document")
public class Document {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "kb_id", nullable = false)
    private Long kbId;

    @Column(length = 200)
    private String name;

    @Column(name = "file_path", length = 500)
    private String filePath;

    @Column(length = 20)
    private String status; // PENDING, PROCESSING, COMPLETED, FAILED

    @Column(name = "chunk_count")
    private Integer chunkCount;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (status == null) {
            status = "PENDING";
        }
        if (chunkCount == null) {
            chunkCount = 0;
        }
    }
}
