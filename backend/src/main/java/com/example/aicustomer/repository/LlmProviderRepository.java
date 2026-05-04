package com.example.aicustomer.repository;

import com.example.aicustomer.model.entity.LlmProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface LlmProviderRepository extends JpaRepository<LlmProvider, Long> {
    Optional<LlmProvider> findByName(String name);
    Optional<LlmProvider> findByIsDefaultTrue();
}
