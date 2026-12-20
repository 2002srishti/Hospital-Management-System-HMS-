package com.chikitsaspace.prescriptionservice.dto.response;

import com.chikitsaspace.prescriptionservice.enums.PrescriptionStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PrescriptionResponse(UUID id, UUID patientId, UUID doctorId, UUID appointmentId,
        String diagnosis, String notes, PrescriptionStatus status, List<PrescriptionItemResponse> items,
        Instant createdAt, Instant updatedAt) {
}
