package com.chikitsaspace.prescriptionservice.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.chikitsaspace.prescriptionservice.entity.Prescription;
import com.chikitsaspace.prescriptionservice.enums.PrescriptionStatus;
import com.chikitsaspace.prescriptionservice.mapper.PrescriptionMapper;
import com.chikitsaspace.prescriptionservice.repository.PrescriptionItemRepository;
import com.chikitsaspace.prescriptionservice.repository.PrescriptionRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PrescriptionStatusTransitionTest {
    @Test
    void completedPrescriptionCannotBeReactivated() {
        PrescriptionRepository prescriptions = mock(PrescriptionRepository.class);
        UUID id = UUID.randomUUID();
        Prescription prescription = new Prescription();
        prescription.setStatus(PrescriptionStatus.COMPLETED);
        when(prescriptions.findById(id)).thenReturn(Optional.of(prescription));
        PrescriptionServiceImpl service = new PrescriptionServiceImpl(prescriptions,
                mock(PrescriptionItemRepository.class), mock(PrescriptionMapper.class),
                mock(PrescriptionValidationService.class), mock(com.chikitsaspace.prescriptionservice.event.PrescriptionEventPublisher.class));

        assertThrows(IllegalArgumentException.class, () -> service.setStatus(id, PrescriptionStatus.ACTIVE));
        verify(prescriptions, never()).save(prescription);
    }
}
