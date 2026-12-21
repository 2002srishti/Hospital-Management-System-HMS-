package com.chikitsaspace.aiservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.AssertTrue;
import java.util.UUID;

public record ChatRequest(
        UUID conversationId,
        @NotBlank @Size(max = 4000) String message,
        @AssertTrue(message = "Consent to external AI processing is required") boolean externalProcessingConsent) {
}
