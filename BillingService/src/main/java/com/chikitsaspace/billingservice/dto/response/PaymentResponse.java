package com.chikitsaspace.billingservice.dto.response;

import com.chikitsaspace.billingservice.enums.PaymentMethod;
import com.chikitsaspace.billingservice.enums.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(UUID id, UUID invoiceId, UUID patientId, BigDecimal amount,
        String currency, String provider, PaymentMethod method, PaymentStatus status,
        String gatewayReference, String checkoutUrl, Instant createdAt) {
}
