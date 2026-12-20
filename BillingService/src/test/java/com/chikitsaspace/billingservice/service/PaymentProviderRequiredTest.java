package com.chikitsaspace.billingservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.chikitsaspace.billingservice.dto.request.PaymentRequest;
import com.chikitsaspace.billingservice.entity.Invoice;
import com.chikitsaspace.billingservice.enums.InvoiceStatus;
import com.chikitsaspace.billingservice.enums.PaymentMethod;
import com.chikitsaspace.billingservice.mapper.PaymentMapper;
import com.chikitsaspace.billingservice.repository.InvoiceRepository;
import com.chikitsaspace.billingservice.repository.PaymentRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class PaymentProviderRequiredTest {
    @Test
    void initiationFailsClearlyWhenProviderAdapterIsMissing() {
        InvoiceRepository invoices = mock(InvoiceRepository.class);
        PaymentRepository payments = mock(PaymentRepository.class);
        Invoice invoice = new Invoice();
        invoice.setStatus(InvoiceStatus.PENDING);
        invoice.setTotalAmount(new BigDecimal("100.00"));
        invoice.setPaidAmount(BigDecimal.ZERO);
        invoice.setCurrency("INR");
        when(payments.findByIdempotencyKey("test-idempotency-key")).thenReturn(Optional.empty());
        when(invoices.findByIdForUpdate(any(UUID.class))).thenReturn(Optional.of(invoice));
        when(payments.existsByInvoiceIdAndStatusIn(any(UUID.class), any())).thenReturn(false);
        PaymentServiceImpl service = new PaymentServiceImpl(payments, invoices, mock(PaymentMapper.class),
                new ObjectMapper(), List.of(), "test-webhook-secret");

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.initiate(new PaymentRequest(UUID.randomUUID(), PaymentMethod.UPI, "missing-provider"),
                        "test-idempotency-key"));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
    }
}
