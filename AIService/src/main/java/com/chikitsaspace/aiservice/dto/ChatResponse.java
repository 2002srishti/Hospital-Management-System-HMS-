package com.chikitsaspace.aiservice.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ChatResponse(
        UUID conversationId,
        String answer,
        List<SourceCitation> citations,
        Instant createdAt) {
}
