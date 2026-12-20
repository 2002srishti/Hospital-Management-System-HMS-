package com.chikitsaspace.prescriptionservice.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.chikitsaspace.prescriptionservice.dto.request.PrescriptionRequest;
import com.chikitsaspace.prescriptionservice.entity.Prescription;
import com.chikitsaspace.prescriptionservice.event.PrescriptionEventPublisher;
import com.chikitsaspace.prescriptionservice.mapper.PrescriptionMapper;
import com.chikitsaspace.prescriptionservice.repository.PrescriptionItemRepository;
import com.chikitsaspace.prescriptionservice.repository.PrescriptionRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PrescriptionCreationTest {
    @Test
    void onePrescriptionPerAppointmentIsEnforcedBeforeSaveOrEvent() {
        PrescriptionRepository prescriptions = mock(PrescriptionRepository.class);
        PrescriptionEventPublisher events = mock(PrescriptionEventPublisher.class);
        UUID appointmentId = UUID.randomUUID();
        when(prescriptions.findByAppointmentId(appointmentId)).thenReturn(Optional.of(new Prescription()));
        var service = new PrescriptionServiceImpl(prescriptions, mock(PrescriptionItemRepository.class),
                mock(PrescriptionMapper.class), mock(PrescriptionValidationService.class), events);

        assertThrows(IllegalArgumentException.class, () -> service.create(new PrescriptionRequest(
                UUID.randomUUID(), UUID.randomUUID(), appointmentId, "Diagnosis", null, null)));

        verify(prescriptions, never()).save(org.mockito.ArgumentMatchers.any(Prescription.class));
        verify(events, never()).enqueue(org.mockito.ArgumentMatchers.any());
    }
}
