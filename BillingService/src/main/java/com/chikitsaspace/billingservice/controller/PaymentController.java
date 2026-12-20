package com.chikitsaspace.billingservice.controller;

import com.chikitsaspace.billingservice.dto.request.PaymentRequest;
import com.chikitsaspace.billingservice.dto.response.PaymentResponse;
import com.chikitsaspace.billingservice.service.PaymentService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {
    private final PaymentService service;
    public PaymentController(PaymentService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@billingScopeAuthorization.canCreatePayment(authentication, #request.invoiceId())")
    public PaymentResponse initiate(@Valid @RequestBody PaymentRequest request,
            @RequestHeader("Idempotency-Key") String idempotencyKey) { return service.initiate(request, idempotencyKey); }

    @GetMapping("/{id}") @PreAuthorize("@billingScopeAuthorization.canReadPayment(authentication, #id)")
    public PaymentResponse get(@PathVariable UUID id) { return service.get(id); }
    @GetMapping("/patient/{patientId}") @PreAuthorize("@billingScopeAuthorization.canReadPatientPayments(authentication, #patientId)")
    public List<PaymentResponse> patient(@PathVariable UUID patientId) { return service.byPatient(patientId); }
    @GetMapping("/invoice/{invoiceId}") @PreAuthorize("@billingScopeAuthorization.canReadInvoicePayments(authentication, #invoiceId)")
    public List<PaymentResponse> invoice(@PathVariable UUID invoiceId) { return service.byInvoice(invoiceId); }
    @PostMapping("/{id}/verify") @PreAuthorize("@billingScopeAuthorization.canReadPayment(authentication, #id)")
    public PaymentResponse verify(@PathVariable UUID id) { return service.verify(id); }
    @PostMapping("/{id}/refund") @PreAuthorize("@billingScopeAuthorization.canRefund(authentication)")
    public PaymentResponse refund(@PathVariable UUID id) { return service.refund(id); }

    @PostMapping("/webhook/{provider}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void webhook(@PathVariable String provider, @RequestHeader("X-Webhook-Signature") String signature,
            @RequestBody String rawBody) { service.webhook(provider, signature, rawBody); }
}
