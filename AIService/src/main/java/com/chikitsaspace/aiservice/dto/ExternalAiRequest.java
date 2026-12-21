package com.chikitsaspace.aiservice.dto;

import jakarta.validation.constraints.AssertTrue;

public record ExternalAiRequest(
        @AssertTrue(message = "Consent to external AI processing is required") boolean externalProcessingConsent) {
}
