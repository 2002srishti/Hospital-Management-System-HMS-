package com.chikitsaspace.appointmentservice.dto.response;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record AvailabilityResponse(UUID id, UUID doctorId, DayOfWeek dayOfWeek,
        LocalTime startTime, LocalTime endTime, int slotDurationMinutes,
        LocalDate effectiveFrom, LocalDate effectiveTo, boolean active) {
}
