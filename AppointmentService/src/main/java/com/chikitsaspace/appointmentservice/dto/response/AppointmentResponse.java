package com.chikitsaspace.appointmentservice.dto.response;

import com.chikitsaspace.appointmentservice.enums.AppointmentStatus;
import com.chikitsaspace.appointmentservice.enums.AppointmentType;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record AppointmentResponse(UUID id, UUID patientId, UUID doctorId, UUID departmentId,
        LocalDate appointmentDate, LocalTime startTime, LocalTime endTime,
        AppointmentType appointmentType, AppointmentStatus status, String reason) {
}
