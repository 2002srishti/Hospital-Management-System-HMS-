package com.chikitsaspace.appointmentservice.dto.request;

import jakarta.validation.constraints.NotNull;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record AvailabilityRequest(@NotNull UUID doctorId, @NotNull DayOfWeek dayOfWeek,
        @NotNull LocalTime startTime, @NotNull LocalTime endTime,
        Integer slotDurationMinutes, @NotNull LocalDate effectiveFrom, LocalDate effectiveTo) {
}
