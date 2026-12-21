package com.chikitsaspace.aiservice.dto;

import java.time.Instant;
import java.util.UUID;

public record ConversationResponse(UUID id, Instant createdAt, Instant updatedAt) {
}
