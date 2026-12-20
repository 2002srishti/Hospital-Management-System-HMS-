package com.chikitsaspace.billingservice.service;

import com.chikitsaspace.billingservice.dto.request.InvoiceRequest;
import com.chikitsaspace.billingservice.dto.response.InvoiceResponse;
import com.chikitsaspace.billingservice.enums.InvoiceStatus;
import java.util.List;
import java.util.UUID;

public interface InvoiceService {
    InvoiceResponse create(InvoiceRequest request);
    List<InvoiceResponse> list(UUID patientId);
    InvoiceResponse get(UUID id);
    InvoiceResponse byAppointment(UUID appointmentId);
    InvoiceResponse setStatus(UUID id, InvoiceStatus status);
    byte[] pdf(UUID id);
    InvoiceResponse createForConfirmedAppointment(UUID patientId, UUID appointmentId, java.math.BigDecimal amount, String currency);
    boolean isAutoInvoiceEnabled();
    java.math.BigDecimal getDefaultAmount();
}
