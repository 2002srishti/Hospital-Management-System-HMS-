package com.chikitsaspace.prescriptionservice.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.chikitsaspace.prescriptionservice.entity.PrescriptionOutboxEvent;
import com.chikitsaspace.prescriptionservice.repository.PrescriptionOutboxRepository;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class PrescriptionEventPublisher {
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper mapper;
    private final PrescriptionOutboxRepository outbox;
    private final String topic;

    public PrescriptionEventPublisher(KafkaTemplate<String, String> kafka, ObjectMapper mapper,
            PrescriptionOutboxRepository outbox,
            @Value("${app.kafka.prescription-topic:prescription.events}") String topic) {
        this.kafka = kafka;
        this.mapper = mapper;
        this.outbox = outbox;
        this.topic = topic;
    }

    /** Called inside the prescription transaction so the event cannot be lost after commit. */
    public void enqueue(PrescriptionCreatedEvent event) {
        try {
            PrescriptionOutboxEvent row = new PrescriptionOutboxEvent();
            row.setEventType("PrescriptionCreatedEvent");
            row.setPayload(mapper.writeValueAsString(event));
            outbox.save(row);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialize prescription event", e);
        }
    }

    @Scheduled(fixedDelayString = "${app.kafka.outbox-poll-ms:1500}")
    @Transactional
    public void publishPending() {
        for (PrescriptionOutboxEvent event : outbox.lockPendingForPublish()) {
            try {
                kafka.send(topic, event.getId().toString(), event.getPayload()).get(5, TimeUnit.SECONDS);
                event.setPublishedAt(Instant.now());
            } catch (Exception e) {
                event.setAttempts(event.getAttempts() + 1);
            }
        }
    }
}
