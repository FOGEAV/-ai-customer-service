package com.example.aicustomer.repository;

import com.example.aicustomer.model.entity.ChatMessage;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    List<ChatMessage> findBySessionIdOrderByCreatedAtDesc(String sessionId, Pageable pageable);
    List<ChatMessage> findBySessionIdOrderByCreatedAtAsc(String sessionId);

    @Query("SELECT c.sessionId FROM ChatMessage c GROUP BY c.sessionId ORDER BY MAX(c.createdAt) DESC")
    List<String> findDistinctSessionIds();

    @Query("SELECT c FROM ChatMessage c WHERE c.sessionId = :sessionId AND c.role = 'USER' ORDER BY c.createdAt ASC")
    List<ChatMessage> findUserMessagesBySessionId(String sessionId);
}
