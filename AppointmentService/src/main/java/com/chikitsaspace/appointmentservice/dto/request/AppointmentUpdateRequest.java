package com.chikitsaspace.appointmentservice.dto.request;

import com.chikitsaspace.appointmentservice.enums.AppointmentType;
import java.time.LocalDate;
import java.time.LocalTime;

public record AppointmentUpdateRequest(LocalDate appointmentDate, LocalTime startTime,
        AppointmentType appointmentType, String reason) {
}
