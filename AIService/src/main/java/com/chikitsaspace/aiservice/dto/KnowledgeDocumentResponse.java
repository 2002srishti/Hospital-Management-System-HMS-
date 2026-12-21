package com.chikitsaspace.aiservice.dto;

import com.chikitsaspace.aiservice.entity.KnowledgeDocumentStatus;
import java.time.Instant;
import java.util.UUID;

public record KnowledgeDocumentResponse(
        UUID id,
        String title,
        String category,
        String sourceName,
        KnowledgeDocumentStatus status,
        Instant createdAt) {
}
