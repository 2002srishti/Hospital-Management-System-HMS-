package com.chikitsaspace.appointmentservice.dto.request;

import com.chikitsaspace.appointmentservice.enums.AppointmentStatus;
import jakarta.validation.constraints.NotNull;

public record AppointmentStatusRequest(@NotNull AppointmentStatus status) {
}
