package com.chikitsaspace.prescriptionservice.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record PrescriptionRequest(@NotNull UUID patientId, @NotNull UUID doctorId,
        @NotNull UUID appointmentId, @NotBlank String diagnosis, String notes,
        @Valid List<PrescriptionItemRequest> items) {
}
