package com.chikitsaspace.billingservice.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record InvoiceRequest(@NotNull UUID patientId, @NotNull UUID appointmentId,
        @NotNull @DecimalMin(value = "0.01") BigDecimal totalAmount,
        String currency, String description, LocalDate dueDate) {
}
