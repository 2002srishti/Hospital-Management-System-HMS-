package com.chikitsaspace.appointmentservice.dto.response;

import com.chikitsaspace.appointmentservice.enums.AppointmentStatus;
import com.chikitsaspace.appointmentservice.enums.AppointmentType;
import com.chikitsaspace.appointmentservice.enums.CancellationReason;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record AppointmentDetailsResponse(UUID id, UUID patientId, UUID doctorId, UUID departmentId,
        LocalDate appointmentDate, LocalTime startTime, LocalTime endTime,
        AppointmentType appointmentType, AppointmentStatus status, CancellationReason cancellationReason,
        String reason, Instant createdAt, Instant updatedAt) {
}
