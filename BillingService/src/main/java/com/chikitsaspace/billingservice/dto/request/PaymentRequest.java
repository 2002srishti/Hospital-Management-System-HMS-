package com.chikitsaspace.billingservice.dto.request;

import com.chikitsaspace.billingservice.enums.PaymentMethod;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record PaymentRequest(@NotNull UUID invoiceId, @NotNull PaymentMethod method,
        @NotBlank String provider) {
}
