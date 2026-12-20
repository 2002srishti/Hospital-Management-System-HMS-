package com.chikitsaspace.appointmentservice.dto.request;

import com.chikitsaspace.appointmentservice.enums.CancellationReason;

public record AppointmentCancellationRequest(CancellationReason reason, String notes) {
}
