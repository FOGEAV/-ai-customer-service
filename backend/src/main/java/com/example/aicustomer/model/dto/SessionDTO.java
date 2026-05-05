package com.example.aicustomer.model.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class SessionDTO {
    private String sessionId;
    private String lastMessage;
    private LocalDateTime lastMessageTime;
    private int messageCount;
}
