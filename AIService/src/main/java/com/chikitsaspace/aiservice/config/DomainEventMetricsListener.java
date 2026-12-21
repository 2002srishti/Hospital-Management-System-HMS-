package com.chikitsaspace.aiservice.config;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class DomainEventMetricsListener {
    private final MeterRegistry meters;

    public DomainEventMetricsListener(MeterRegistry meters) {
        this.meters = meters;
    }

    @KafkaListener(topics = "${app.kafka.appointment-topic:appointment.events}")
    public void appointmentEvent(String ignoredPayload) {
        meters.counter("aiservice.domain.events.consumed", "topic", "appointment").increment();
    }

    @KafkaListener(topics = "${app.kafka.prescription-topic:prescription.events}")
    public void prescriptionEvent(String ignoredPayload) {
        meters.counter("aiservice.domain.events.consumed", "topic", "prescription").increment();
    }
}
