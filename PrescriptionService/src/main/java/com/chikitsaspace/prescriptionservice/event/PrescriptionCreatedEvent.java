package com.chikitsaspace.prescriptionservice.event;

import java.time.Instant;
import java.util.UUID;

public record PrescriptionCreatedEvent(UUID prescriptionId, UUID patientId, UUID doctorId,
        UUID appointmentId, Instant occurredAt) { }
