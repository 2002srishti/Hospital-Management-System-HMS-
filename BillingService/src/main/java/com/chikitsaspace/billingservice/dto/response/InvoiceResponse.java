package com.chikitsaspace.billingservice.dto.response;

import com.chikitsaspace.billingservice.enums.InvoiceStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record InvoiceResponse(UUID id, String invoiceNumber, UUID patientId, UUID appointmentId,
        BigDecimal totalAmount, BigDecimal paidAmount, String currency, InvoiceStatus status,
        String description, LocalDate dueDate, Instant createdAt) {
}
