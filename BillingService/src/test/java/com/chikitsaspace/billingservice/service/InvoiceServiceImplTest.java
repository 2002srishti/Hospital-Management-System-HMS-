package com.chikitsaspace.billingservice.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.chikitsaspace.billingservice.client.AppointmentServiceClient;
import com.chikitsaspace.billingservice.dto.request.InvoiceRequest;
import com.chikitsaspace.billingservice.mapper.InvoiceMapper;
import com.chikitsaspace.billingservice.repository.InvoiceRepository;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class InvoiceServiceImplTest {
    @Test
    void invoiceCannotBeCreatedForUnconfirmedAppointment() {
        InvoiceRepository invoices = mock(InvoiceRepository.class);
        AppointmentServiceClient appointments = mock(AppointmentServiceClient.class);
        var service = new InvoiceServiceImpl(invoices, mock(InvoiceMapper.class), appointments,
                false, BigDecimal.ZERO);
        UUID patientId = UUID.randomUUID();
        UUID appointmentId = UUID.randomUUID();
        when(appointments.get(appointmentId)).thenReturn(Map.of(
                "patientId", patientId.toString(), "status", "PENDING"));

        assertThrows(IllegalArgumentException.class, () -> service.create(new InvoiceRequest(patientId,
                appointmentId, new BigDecimal("100.00"), "INR", "Consultation", null)));

        verify(invoices, never()).save(org.mockito.ArgumentMatchers.any());
        verify(invoices, never()).findByAppointmentId(appointmentId);
    }
}
