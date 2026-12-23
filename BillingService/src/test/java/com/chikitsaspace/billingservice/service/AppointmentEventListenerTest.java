package com.chikitsaspace.billingservice.service;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AppointmentEventListenerTest {
    @Test
    void confirmedAppointmentCreatesInvoiceWhenAutoInvoicingIsEnabled() {
        InvoiceService invoices = mock(InvoiceService.class);
        UUID patientId = UUID.randomUUID();
        UUID appointmentId = UUID.randomUUID();
        when(invoices.isAutoInvoiceEnabled()).thenReturn(true);
        when(invoices.getDefaultAmount()).thenReturn(new BigDecimal("80.00"));
        AppointmentEventListener listener = new AppointmentEventListener(new ObjectMapper(), invoices);
        String event = """
                {"eventType":"AppointmentCreatedEvent","status":"CONFIRMED",
                 "patientId":"%s","appointmentId":"%s"}
                """.formatted(patientId, appointmentId);

        listener.onAppointmentEvent(event);

        verify(invoices).createForConfirmedAppointment(
                patientId, appointmentId, new BigDecimal("80.00"), "INR");
    }

    @Test
    void ignoresUnconfirmedAppointments() {
        InvoiceService invoices = mock(InvoiceService.class);
        AppointmentEventListener listener = new AppointmentEventListener(new ObjectMapper(), invoices);

        listener.onAppointmentEvent("""
                {"eventType":"AppointmentCreatedEvent","status":"PENDING",
                 "patientId":"%s","appointmentId":"%s"}
                """.formatted(UUID.randomUUID(), UUID.randomUUID()));

        verify(invoices, never()).createForConfirmedAppointment(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyString());
    }
}
