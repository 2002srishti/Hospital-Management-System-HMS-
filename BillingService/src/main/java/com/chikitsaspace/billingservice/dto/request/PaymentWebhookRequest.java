package com.chikitsaspace.billingservice.dto.request;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentWebhookRequest(String eventId, UUID paymentId, String status,
        BigDecimal amount, String currency, String gatewayReference) { }
