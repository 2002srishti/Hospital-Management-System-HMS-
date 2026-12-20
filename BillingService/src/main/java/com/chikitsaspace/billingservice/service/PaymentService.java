package com.chikitsaspace.billingservice.service;

import com.chikitsaspace.billingservice.dto.request.PaymentRequest;
import com.chikitsaspace.billingservice.dto.response.PaymentResponse;
import java.util.List;
import java.util.UUID;

public interface PaymentService {
    PaymentResponse initiate(PaymentRequest request, String idempotencyKey);
    PaymentResponse get(UUID id);
    List<PaymentResponse> byPatient(UUID id);
    List<PaymentResponse> byInvoice(UUID id);
    PaymentResponse verify(UUID id);
    PaymentResponse refund(UUID id);
    void webhook(String provider, String signature, String rawBody);
}
