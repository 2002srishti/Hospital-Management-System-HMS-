package com.chikitsaspace.billingservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.chikitsaspace.billingservice.dto.request.PaymentWebhookRequest;
import com.chikitsaspace.billingservice.entity.Invoice;
import com.chikitsaspace.billingservice.entity.Payment;
import com.chikitsaspace.billingservice.enums.InvoiceStatus;
import com.chikitsaspace.billingservice.enums.PaymentStatus;
import com.chikitsaspace.billingservice.mapper.PaymentMapper;
import com.chikitsaspace.billingservice.repository.InvoiceRepository;
import com.chikitsaspace.billingservice.repository.PaymentRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class PaymentServiceImplTest {
    private static final String WEBHOOK_SECRET = "test-webhook-secret";

    @Test
    void rejectsInvalidWebhookSignatureBeforeLookingUpPayment() {
        PaymentRepository payments = mock(PaymentRepository.class);
        PaymentServiceImpl service = service(payments, mock(InvoiceRepository.class));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.webhook("gateway", "invalid", "{}"));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
        verify(payments, never()).findById(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void verifiedSuccessfulWebhookMarksPaymentAndInvoicePaid() throws Exception {
        PaymentRepository payments = mock(PaymentRepository.class);
        InvoiceRepository invoices = mock(InvoiceRepository.class);
        UUID paymentId = UUID.randomUUID();
        UUID invoiceId = UUID.randomUUID();
        Payment payment = new Payment();
        payment.setInvoiceId(invoiceId);
        payment.setAmount(new BigDecimal("75.00"));
        payment.setCurrency("INR");
        payment.setProvider("gateway");
        payment.setGatewayReference("gateway-ref");
        payment.setStatus(PaymentStatus.INITIATED);
        Invoice invoice = new Invoice();
        invoice.setTotalAmount(new BigDecimal("75.00"));
        invoice.setPaidAmount(BigDecimal.ZERO);
        invoice.setStatus(InvoiceStatus.PENDING);
        when(payments.findById(paymentId)).thenReturn(Optional.of(payment));
        when(payments.findByInvoiceIdOrderByCreatedAtDesc(invoiceId)).thenReturn(List.of(payment));
        when(invoices.findById(invoiceId)).thenReturn(Optional.of(invoice));

        ObjectMapper json = new ObjectMapper();
        String body = json.writeValueAsString(new PaymentWebhookRequest(
                "event-1", paymentId, "SUCCESS", new BigDecimal("75.00"), "INR", "gateway-ref"));
        PaymentServiceImpl service = new PaymentServiceImpl(
                payments, invoices, mock(PaymentMapper.class), json, List.of(), WEBHOOK_SECRET);

        service.webhook("gateway", sign(body), body);

        assertEquals(PaymentStatus.SUCCESS, payment.getStatus());
        assertEquals(new BigDecimal("75.00"), invoice.getPaidAmount());
        assertEquals(InvoiceStatus.PAID, invoice.getStatus());
        verify(payments).save(payment);
        verify(invoices).save(invoice);
    }

    private PaymentServiceImpl service(PaymentRepository payments, InvoiceRepository invoices) {
        return new PaymentServiceImpl(
                payments, invoices, mock(PaymentMapper.class), new ObjectMapper(), List.of(), WEBHOOK_SECRET);
    }

    private String sign(String body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(WEBHOOK_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
    }
}
