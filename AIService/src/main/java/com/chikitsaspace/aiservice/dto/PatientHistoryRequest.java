package com.chikitsaspace.aiservice.dto;

import jakarta.validation.constraints.AssertTrue;

public record PatientHistoryRequest(
        @AssertTrue(message = "Consent to external AI processing is required") boolean externalProcessingConsent,
        @AssertTrue(message = "Patient consent is required") boolean patientConsentConfirmed) {
}
