package com.chikitsaspace.billingservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class AppointmentEventListener {
    private final ObjectMapper json;
    private final InvoiceService invoices;
    public AppointmentEventListener(ObjectMapper json, InvoiceService invoices) { this.json = json; this.invoices = invoices; }

    @KafkaListener(topics = "${app.kafka.appointment-topic:appointment.events}", groupId = "billing-service")
    public void onAppointmentEvent(String payload) {
        try {
            Map<?, ?> event = json.readValue(payload, Map.class);
            if (!"AppointmentCreatedEvent".equals(event.get("eventType")) || !"CONFIRMED".equals(event.get("status"))) return;
            if (!invoices.isAutoInvoiceEnabled()) return;
            invoices.createForConfirmedAppointment(UUID.fromString(event.get("patientId").toString()),
                    UUID.fromString(event.get("appointmentId").toString()),
                    invoices.getDefaultAmount(), "INR");
        } catch (Exception e) {
            throw new IllegalStateException("Could not process appointment billing event", e);
        }
    }
}
