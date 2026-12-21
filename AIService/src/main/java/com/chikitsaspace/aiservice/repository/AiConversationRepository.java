package com.chikitsaspace.aiservice.repository;

import com.chikitsaspace.aiservice.entity.AiConversation;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiConversationRepository extends JpaRepository<AiConversation, UUID> {
    Optional<AiConversation> findByIdAndOwnerSubject(UUID id, String ownerSubject);
    List<AiConversation> findByOwnerSubjectOrderByUpdatedAtDesc(String ownerSubject);
    long countByOwnerSubject(String ownerSubject);
}
