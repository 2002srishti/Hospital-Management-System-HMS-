package com.chikitsaspace.aiservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class ExternalAiProcessingPolicy {
    private final boolean enabled;

    public ExternalAiProcessingPolicy(
            @Value("${app.ai.external-processing-enabled:false}") boolean enabled) {
        this.enabled = enabled;
    }

    public void requireEnabled() {
        if (!enabled) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "External AI processing is disabled until privacy and compliance controls are approved");
        }
    }

    public void requireConsent(boolean consent) {
        if (!consent) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Consent to external AI processing is required");
        }
        requireEnabled();
    }
}
