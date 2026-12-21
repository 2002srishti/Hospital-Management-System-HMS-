package com.chikitsaspace.aiservice.repository;

import com.chikitsaspace.aiservice.entity.KnowledgeDocument;
import com.chikitsaspace.aiservice.entity.KnowledgeDocumentStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KnowledgeDocumentRepository extends JpaRepository<KnowledgeDocument, UUID> {
    List<KnowledgeDocument> findByStatusOrderByCreatedAtDesc(KnowledgeDocumentStatus status);
    long countByStatus(KnowledgeDocumentStatus status);
}
