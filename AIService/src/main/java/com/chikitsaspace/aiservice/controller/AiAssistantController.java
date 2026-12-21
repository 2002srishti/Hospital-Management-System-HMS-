package com.chikitsaspace.aiservice.controller;

import com.chikitsaspace.aiservice.dto.ChatRequest;
import com.chikitsaspace.aiservice.dto.ChatResponse;
import com.chikitsaspace.aiservice.dto.ConversationResponse;
import com.chikitsaspace.aiservice.dto.ExternalAiRequest;
import com.chikitsaspace.aiservice.dto.PatientHistoryRequest;
import com.chikitsaspace.aiservice.dto.MessageResponse;
import com.chikitsaspace.aiservice.service.AiAssistantService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/assistant")
public class AiAssistantController {
    private final AiAssistantService service;

    public AiAssistantController(AiAssistantService service) {
        this.service = service;
    }

    @PostMapping("/chat")
    @PreAuthorize("hasAnyRole('PATIENT', 'DOCTOR')")
    public ChatResponse chat(@Valid @RequestBody ChatRequest request, Authentication authentication) {
        return service.chat(request, authentication.getName());
    }

    @GetMapping("/conversations")
    @PreAuthorize("hasAnyRole('PATIENT', 'DOCTOR')")
    public List<ConversationResponse> conversations(Authentication authentication) {
        return service.listConversations(authentication.getName());
    }

    @GetMapping("/conversations/{id}/messages")
    @PreAuthorize("hasAnyRole('PATIENT', 'DOCTOR')")
    public List<MessageResponse> messages(@PathVariable UUID id, Authentication authentication) {
        return service.listMessages(id, authentication.getName());
    }

    @DeleteMapping("/conversations/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('PATIENT', 'DOCTOR')")
    public void deleteConversation(@PathVariable UUID id, Authentication authentication) {
        service.deleteConversation(id, authentication.getName());
    }

    @PostMapping("/appointments/{id}/guidance")
    @PreAuthorize("hasAnyRole('PATIENT', 'DOCTOR')")
    public AssistantTextResponse appointmentGuidance(@PathVariable UUID id, @Valid @RequestBody ExternalAiRequest request) {
        return new AssistantTextResponse(service.appointmentGuidance(id, request.externalProcessingConsent()));
    }

    @PostMapping("/prescriptions/{id}/explanation")
    @PreAuthorize("hasAnyRole('PATIENT', 'DOCTOR')")
    public AssistantTextResponse prescriptionExplanation(@PathVariable UUID id, @Valid @RequestBody ExternalAiRequest request) {
        return new AssistantTextResponse(service.prescriptionExplanation(id, request.externalProcessingConsent()));
    }

    @PostMapping("/patients/{id}/history-summary")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN', 'SUPER_ADMIN')")
    public AssistantTextResponse patientHistory(
            @PathVariable UUID id, @Valid @RequestBody PatientHistoryRequest request) {
        return new AssistantTextResponse(service.patientHistory(id, request.patientConsentConfirmed()));
    }

    public record AssistantTextResponse(String text) {
    }
}
