package com.chikitsaspace.billingservice.mapper;

import com.chikitsaspace.billingservice.dto.response.InvoiceResponse;
import com.chikitsaspace.billingservice.entity.Invoice;
import org.springframework.stereotype.Component;

@Component
public class InvoiceMapper {
    public InvoiceResponse toResponse(Invoice i) {
        return new InvoiceResponse(i.getId(), i.getInvoiceNumber(), i.getPatientId(), i.getAppointmentId(),
                i.getTotalAmount(), i.getPaidAmount(), i.getCurrency(), i.getStatus(), i.getDescription(),
                i.getDueDate(), i.getCreatedAt());
    }
}
