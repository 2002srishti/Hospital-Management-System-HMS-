package com.chikitsaspace.billingservice.mapper;

import com.chikitsaspace.billingservice.dto.response.PaymentResponse;
import com.chikitsaspace.billingservice.entity.Payment;
import org.springframework.stereotype.Component;

@Component
public class PaymentMapper {
    public PaymentResponse toResponse(Payment p) {
        return new PaymentResponse(p.getId(), p.getInvoiceId(), p.getPatientId(), p.getAmount(), p.getCurrency(),
                p.getProvider(), p.getMethod(), p.getStatus(), p.getGatewayReference(), p.getCheckoutUrl(), p.getCreatedAt());
    }
}
