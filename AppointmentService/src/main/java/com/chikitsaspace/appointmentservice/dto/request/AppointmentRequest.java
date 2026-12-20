package com.chikitsaspace.appointmentservice.dto.request;

import com.chikitsaspace.appointmentservice.enums.AppointmentType;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record AppointmentRequest(@NotNull UUID patientId, @NotNull UUID doctorId,
        @NotNull UUID departmentId, @NotNull LocalDate appointmentDate, @NotNull LocalTime startTime,
        @NotNull AppointmentType appointmentType, String reason) {
}
