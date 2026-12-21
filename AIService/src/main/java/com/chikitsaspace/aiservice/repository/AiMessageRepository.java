package com.chikitsaspace.aiservice.repository;

import com.chikitsaspace.aiservice.entity.AiMessage;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiMessageRepository extends JpaRepository<AiMessage, UUID> {
    List<AiMessage> findTop20ByConversation_IdOrderByCreatedAtDesc(UUID conversationId);
}
