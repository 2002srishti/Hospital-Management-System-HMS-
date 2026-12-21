package com.chikitsaspace.aiservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import com.chikitsaspace.aiservice.client.AppointmentServiceClient;
import com.chikitsaspace.aiservice.client.PrescriptionServiceClient;
import com.chikitsaspace.aiservice.config.ExternalAiProcessingPolicy;
import com.chikitsaspace.aiservice.dto.ChatRequest;
import com.chikitsaspace.aiservice.repository.AiConversationRepository;
import com.chikitsaspace.aiservice.repository.AiMessageRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class AiAssistantServiceConsentTest {
    private final AiConversationRepository conversations = mock(AiConversationRepository.class);
    private final AiMessageRepository messages = mock(AiMessageRepository.class);
    private final KnowledgeVectorService knowledge = mock(KnowledgeVectorService.class);
    private final AiModelService model = mock(AiModelService.class);
    private final AppointmentServiceClient appointments = mock(AppointmentServiceClient.class);
    private final PrescriptionServiceClient prescriptions = mock(PrescriptionServiceClient.class);

    @Test
    void deniesChatBeforeKnowledgeRetrievalWithoutConsent() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service(true).chat(new ChatRequest(null, "What are visiting hours?", false), "patient"));

        assertEquals(403, exception.getStatusCode().value());
        verifyNoInteractions(conversations, messages, knowledge, model);
    }

    @Test
    void deniesOneShotAssistantCallsBeforeReadingPatientRecordsWithoutConsent() {
        AiAssistantService service = service(true);

        assertEquals(403, assertThrows(
                ResponseStatusException.class,
                () -> service.appointmentGuidance(UUID.randomUUID(), false)).getStatusCode().value());
        assertEquals(403, assertThrows(
                ResponseStatusException.class,
                () -> service.prescriptionExplanation(UUID.randomUUID(), false)).getStatusCode().value());
        assertEquals(403, assertThrows(
                ResponseStatusException.class,
                () -> service.patientHistory(UUID.randomUUID(), false)).getStatusCode().value());

        verifyNoInteractions(appointments, prescriptions, model);
    }

    @Test
    void deniesProcessingWhenGlobalExternalAiSettingIsDisabled() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service(false).chat(new ChatRequest(null, "What are visiting hours?", true), "patient"));

        assertEquals(503, exception.getStatusCode().value());
        verifyNoInteractions(conversations, messages, knowledge, model);
    }

    private AiAssistantService service(boolean externalProcessingEnabled) {
        return new AiAssistantService(
                conversations,
                messages,
                knowledge,
                model,
                appointments,
                prescriptions,
                new ObjectMapper(),
                new ExternalAiProcessingPolicy(externalProcessingEnabled));
    }
}
