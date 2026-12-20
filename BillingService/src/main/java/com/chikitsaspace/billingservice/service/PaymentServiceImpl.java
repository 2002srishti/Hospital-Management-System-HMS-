package com.chikitsaspace.billingservice.service;

import com.chikitsaspace.billingservice.dto.request.PaymentRequest;
import com.chikitsaspace.billingservice.dto.request.PaymentWebhookRequest;
import com.chikitsaspace.billingservice.dto.response.PaymentResponse;
import com.chikitsaspace.billingservice.entity.Invoice;
import com.chikitsaspace.billingservice.entity.Payment;
import com.chikitsaspace.billingservice.enums.InvoiceStatus;
import com.chikitsaspace.billingservice.enums.PaymentStatus;
import com.chikitsaspace.billingservice.exception.InvoiceNotFoundException;
import com.chikitsaspace.billingservice.gateway.PaymentGateway;
import com.chikitsaspace.billingservice.mapper.PaymentMapper;
import com.chikitsaspace.billingservice.repository.InvoiceRepository;
import com.chikitsaspace.billingservice.repository.PaymentRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class PaymentServiceImpl implements PaymentService {
    private final PaymentRepository payments;
    private final InvoiceRepository invoices;
    private final PaymentMapper mapper;
    private final ObjectMapper json;
    private final String webhookSecret;
    private final List<PaymentGateway> gateways;

    public PaymentServiceImpl(PaymentRepository payments, InvoiceRepository invoices, PaymentMapper mapper,
            ObjectMapper json, List<PaymentGateway> gateways,
            @Value("${billing.webhook-secret:}") String webhookSecret) {
        this.payments = payments; this.invoices = invoices; this.mapper = mapper; this.json = json;
        this.gateways = gateways; this.webhookSecret = webhookSecret;
    }

    @Override @Transactional
    public PaymentResponse initiate(PaymentRequest request, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) throw new IllegalArgumentException("Idempotency-Key header is required");
        var existing = payments.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            Payment p = existing.get();
            if (!p.getInvoiceId().equals(request.invoiceId())
                    || !p.getProvider().equalsIgnoreCase(request.provider()) || p.getMethod() != request.method())
                throw new IllegalArgumentException("Idempotency-Key was already used for a different payment request");
            return mapper.toResponse(p);
        }
        Invoice invoice = invoices.findByIdForUpdate(request.invoiceId()).orElseThrow(() -> new InvoiceNotFoundException(request.invoiceId()));
        if (invoice.getStatus() == InvoiceStatus.CANCELLED || invoice.getStatus() == InvoiceStatus.PAID)
            throw new IllegalArgumentException("Invoice is not payable");
        if (payments.existsByInvoiceIdAndStatusIn(invoice.getId(), List.of(PaymentStatus.INITIATED, PaymentStatus.PROCESSING)))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A payment attempt for this invoice is still pending");
        BigDecimal amount = invoice.getTotalAmount().subtract(invoice.getPaidAmount());
        String provider = request.provider().trim().toLowerCase(Locale.ROOT);
        PaymentGateway gateway = gateway(provider);
        PaymentGateway.PaymentInitiation initiation = gateway.initiate(idempotencyKey, amount,
                invoice.getCurrency(), request.method());
        if (initiation == null || initiation.gatewayReference() == null || initiation.gatewayReference().isBlank())
            throw new IllegalStateException("Payment provider returned no gateway reference");
        Payment payment = new Payment(); payment.setInvoiceId(invoice.getId()); payment.setPatientId(invoice.getPatientId());
        payment.setAmount(amount); payment.setCurrency(invoice.getCurrency());
        payment.setProvider(provider); payment.setMethod(request.method());
        payment.setStatus(PaymentStatus.INITIATED); payment.setIdempotencyKey(idempotencyKey);
        payment.setGatewayReference(initiation.gatewayReference()); payment.setCheckoutUrl(initiation.checkoutUrl());
        return mapper.toResponse(payments.save(payment));
    }

    @Override @Transactional(readOnly = true)
    public PaymentResponse get(UUID id) { return mapper.toResponse(find(id)); }
    @Override @Transactional(readOnly = true)
    public List<PaymentResponse> byPatient(UUID id) { return payments.findByPatientIdOrderByCreatedAtDesc(id).stream().map(mapper::toResponse).toList(); }
    @Override @Transactional(readOnly = true)
    public List<PaymentResponse> byInvoice(UUID id) { return payments.findByInvoiceIdOrderByCreatedAtDesc(id).stream().map(mapper::toResponse).toList(); }
    @Override @Transactional(readOnly = true)
    public PaymentResponse verify(UUID id) { return mapper.toResponse(find(id)); }

    @Override @Transactional
    public PaymentResponse refund(UUID id) {
        Payment payment = find(id);
        if (payment.getStatus() != PaymentStatus.SUCCESS) throw new IllegalArgumentException("Only successful payments can be refunded");
        if (payment.getGatewayReference() == null || payment.getGatewayReference().isBlank())
            throw new IllegalStateException("Payment has no provider reference and cannot be refunded");
        gateway(payment.getProvider()).requestRefund("refund:" + payment.getId(), payment.getGatewayReference());
        payment.setStatus(PaymentStatus.PROCESSING);
        return mapper.toResponse(payments.save(payment));
    }

    @Override @Transactional
    public void webhook(String provider, String signature, String rawBody) {
        if (webhookSecret.isBlank()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Payment webhook secret is not configured");
        verifySignature(signature, rawBody);
        final PaymentWebhookRequest event;
        try { event = json.readValue(rawBody, PaymentWebhookRequest.class); }
        catch (Exception e) { throw new IllegalArgumentException("Invalid payment webhook payload", e); }
        if (event == null || event.paymentId() == null || event.status() == null || event.status().isBlank())
            throw new IllegalArgumentException("Webhook requires paymentId and status");
        Payment payment = payments.findById(event.paymentId()).orElseThrow(() -> new IllegalArgumentException("Unknown payment"));
        if (!payment.getProvider().equalsIgnoreCase(provider)) throw new IllegalArgumentException("Webhook provider does not match payment");
        if (event.amount() == null || event.amount().compareTo(payment.getAmount()) != 0 || !payment.getCurrency().equalsIgnoreCase(event.currency()))
            throw new IllegalArgumentException("Webhook amount or currency does not match the payment");
        if (event.gatewayReference() != null && payment.getGatewayReference() != null
                && !payment.getGatewayReference().equals(event.gatewayReference())) throw new IllegalArgumentException("Gateway reference mismatch");
        if (payment.getStatus() == PaymentStatus.SUCCESS || payment.getStatus() == PaymentStatus.REFUNDED) return;
        String state = event.status().toUpperCase(Locale.ROOT);
        switch (state) {
            case "SUCCESS", "COMPLETED", "CAPTURED" -> payment.setStatus(PaymentStatus.SUCCESS);
            case "REFUNDED" -> payment.setStatus(PaymentStatus.REFUNDED);
            case "FAILED", "CANCELLED", "CANCELED", "EXPIRED" -> payment.setStatus(PaymentStatus.FAILED);
            default -> payment.setStatus(PaymentStatus.PROCESSING);
        }
        if (event.gatewayReference() != null) payment.setGatewayReference(event.gatewayReference());
        payments.save(payment);
        updateInvoice(payment.getInvoiceId());
    }

    private Payment find(UUID id) { return payments.findById(id).orElseThrow(() -> new IllegalArgumentException("Payment not found: " + id)); }
    private PaymentGateway gateway(String provider) {
        return gateways.stream().filter(g -> g.providerCode() != null && g.providerCode().equalsIgnoreCase(provider))
                .findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "Payment provider is not configured: " + provider));
    }
    private void updateInvoice(UUID invoiceId) {
        Invoice invoice = invoices.findById(invoiceId).orElseThrow(() -> new InvoiceNotFoundException(invoiceId));
        BigDecimal paid = payments.findByInvoiceIdOrderByCreatedAtDesc(invoiceId).stream()
                .filter(p -> p.getStatus() == PaymentStatus.SUCCESS).map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        invoice.setPaidAmount(paid);
        invoice.setStatus(paid.compareTo(invoice.getTotalAmount()) >= 0 ? InvoiceStatus.PAID
                : paid.signum() > 0 ? InvoiceStatus.PARTIALLY_PAID : InvoiceStatus.PENDING);
        invoices.save(invoice);
    }
    private void verifySignature(String signature, String body) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String expected = HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
            String supplied = signature == null ? "" : signature.replaceFirst("(?i)^sha256=", "").trim();
            if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII), supplied.getBytes(StandardCharsets.US_ASCII)))
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid payment webhook signature");
        } catch (ResponseStatusException e) { throw e; }
        catch (Exception e) { throw new IllegalStateException("Webhook signature verification failed", e); }
    }
}
