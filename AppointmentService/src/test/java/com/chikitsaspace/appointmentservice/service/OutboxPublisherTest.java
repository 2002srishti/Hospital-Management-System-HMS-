package com.chikitsaspace.appointmentservice.service;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.chikitsaspace.appointmentservice.entity.OutboxEvent;
import com.chikitsaspace.appointmentservice.repository.OutboxEventRepository;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

class OutboxPublisherTest {
    @Test
    void marksAnEventPublishedOnlyAfterKafkaAcknowledgesIt() {
        OutboxEvent event = mock(OutboxEvent.class);
        when(event.getId()).thenReturn(UUID.randomUUID());
        when(event.getPayload()).thenReturn("{\"eventType\":\"AppointmentCreatedEvent\"}");
        OutboxEventRepository events = mock(OutboxEventRepository.class);
        when(events.lockPendingForPublish()).thenReturn(List.of(event));
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
        when(kafka.send(eq("appointment.events"), anyString(), anyString()))
                .thenReturn(CompletableFuture.completedFuture(null));
        OutboxPublisher publisher = new OutboxPublisher(events, kafka, "appointment.events");

        publisher.publishPending();

        verify(event).setPublishedAt(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void incrementsAttemptsWhenKafkaSendFails() {
        OutboxEvent event = mock(OutboxEvent.class);
        when(event.getId()).thenReturn(UUID.randomUUID());
        when(event.getPayload()).thenReturn("{}");
        when(event.getAttempts()).thenReturn(2);
        OutboxEventRepository events = mock(OutboxEventRepository.class);
        when(events.lockPendingForPublish()).thenReturn(List.of(event));
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
        CompletableFuture<SendResult<String, String>> failedSend = new CompletableFuture<>();
        failedSend.completeExceptionally(new IllegalStateException("broker unavailable"));
        when(kafka.send(eq("appointment.events"), anyString(), anyString())).thenReturn(failedSend);
        OutboxPublisher publisher = new OutboxPublisher(events, kafka, "appointment.events");

        publisher.publishPending();

        verify(event).setAttempts(3);
    }
}
