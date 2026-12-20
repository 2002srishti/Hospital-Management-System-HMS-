package com.chikitsaspace.billingservice.dto.request;

import com.chikitsaspace.billingservice.enums.InvoiceStatus;
import jakarta.validation.constraints.NotNull;

public record InvoiceStatusRequest(@NotNull InvoiceStatus status) { }
