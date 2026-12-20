package com.chikitsaspace.appointmentservice.service;

import com.chikitsaspace.appointmentservice.entity.OutboxEvent;
import com.chikitsaspace.appointmentservice.repository.OutboxEventRepository;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class OutboxPublisher {
    private final OutboxEventRepository events;
    private final KafkaTemplate<String, String> kafka;
    private final String topic;

    public OutboxPublisher(OutboxEventRepository events, KafkaTemplate<String, String> kafka,
            @Value("${app.kafka.appointment-topic:appointment.events}") String topic) {
        this.events = events; this.kafka = kafka; this.topic = topic;
    }

    @Scheduled(fixedDelayString = "${app.kafka.outbox-poll-ms:1500}")
    @Transactional
    public void publishPending() {
        for (OutboxEvent event : events.lockPendingForPublish()) {
            try {
                kafka.send(topic, event.getId().toString(), event.getPayload()).get(5, TimeUnit.SECONDS);
                event.setPublishedAt(Instant.now());
            } catch (Exception e) {
                event.setAttempts(event.getAttempts() + 1);
            }
        }
    }
}
