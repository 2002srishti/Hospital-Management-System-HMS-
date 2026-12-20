package com.chikitsaspace.billingservice.service;

import com.chikitsaspace.billingservice.client.AppointmentServiceClient;
import com.chikitsaspace.billingservice.dto.request.InvoiceRequest;
import com.chikitsaspace.billingservice.dto.response.InvoiceResponse;
import com.chikitsaspace.billingservice.entity.Invoice;
import com.chikitsaspace.billingservice.enums.InvoiceStatus;
import com.chikitsaspace.billingservice.exception.InvoiceNotFoundException;
import com.chikitsaspace.billingservice.mapper.InvoiceMapper;
import com.chikitsaspace.billingservice.repository.InvoiceRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InvoiceServiceImpl implements InvoiceService {
    private final InvoiceRepository invoices;
    private final InvoiceMapper mapper;
    private final AppointmentServiceClient appointments;
    private final boolean autoInvoice;
    private final BigDecimal defaultAmount;

    public InvoiceServiceImpl(InvoiceRepository invoices, InvoiceMapper mapper, AppointmentServiceClient appointments,
            @Value("${billing.auto-invoice-enabled:false}") boolean autoInvoice,
            @Value("${billing.default-appointment-amount:0.00}") BigDecimal defaultAmount) {
        this.invoices = invoices; this.mapper = mapper; this.appointments = appointments;
        this.autoInvoice = autoInvoice; this.defaultAmount = defaultAmount;
    }

    @Override @Transactional
    public InvoiceResponse create(InvoiceRequest request) {
        var appointment = appointments.get(request.appointmentId());
        if (!"CONFIRMED".equals(appointment.get("status"))) throw new IllegalArgumentException("Only confirmed appointments can be invoiced");
        if (!request.patientId().toString().equals(String.valueOf(appointment.get("patientId"))))
            throw new IllegalArgumentException("patientId does not match the appointment");
        return createForConfirmedAppointment(request.patientId(), request.appointmentId(), request.totalAmount(), request.currency(), request.description(), request.dueDate());
    }

    @Override @Transactional(readOnly = true)
    public List<InvoiceResponse> list(UUID patientId) {
        var rows = patientId == null ? invoices.findAll() : invoices.findByPatientIdOrderByCreatedAtDesc(patientId);
        return rows.stream().map(mapper::toResponse).toList();
    }

    @Override @Transactional(readOnly = true)
    public InvoiceResponse get(UUID id) { return mapper.toResponse(find(id)); }

    @Override @Transactional(readOnly = true)
    public InvoiceResponse byAppointment(UUID appointmentId) {
        return invoices.findByAppointmentId(appointmentId).map(mapper::toResponse)
                .orElseThrow(() -> new InvoiceNotFoundException("Invoice not found for appointment " + appointmentId));
    }

    @Override @Transactional
    public InvoiceResponse setStatus(UUID id, InvoiceStatus status) {
        if (status == InvoiceStatus.PAID || status == InvoiceStatus.PARTIALLY_PAID)
            throw new IllegalArgumentException("Invoice payment status is updated only from verified payment events");
        Invoice invoice = find(id);
        if (invoice.getStatus() == InvoiceStatus.PAID) throw new IllegalArgumentException("Paid invoices cannot be changed");
        invoice.setStatus(status);
        return mapper.toResponse(invoices.save(invoice));
    }

    @Override @Transactional(readOnly = true)
    public byte[] pdf(UUID id) {
        Invoice i = find(id);
        return com.chikitsaspace.billingservice.util.SimplePdf.render(List.of("Invoice " + i.getInvoiceNumber(),
                "Patient: " + i.getPatientId(), "Appointment: " + i.getAppointmentId(),
                "Amount: " + i.getTotalAmount() + " " + i.getCurrency(), "Paid: " + i.getPaidAmount(),
                "Status: " + i.getStatus(), "Description: " + (i.getDescription() == null ? "" : i.getDescription())));
    }

    @Override @Transactional
    public InvoiceResponse createForConfirmedAppointment(UUID patientId, UUID appointmentId, BigDecimal amount, String currency) {
        return createForConfirmedAppointment(patientId, appointmentId, amount, currency, "Appointment billing", LocalDate.now().plusDays(30));
    }

    @Transactional
    public InvoiceResponse createForConfirmedAppointment(UUID patientId, UUID appointmentId, BigDecimal amount,
            String currency, String description, LocalDate dueDate) {
        if (!autoInvoice && amount != null && amount.compareTo(BigDecimal.ZERO) == 0)
            throw new IllegalArgumentException("Automatic invoicing is disabled by billing policy");
        if (invoices.findByAppointmentId(appointmentId).isPresent()) return byAppointment(appointmentId);
        Invoice invoice = new Invoice();
        invoice.setInvoiceNumber("INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        invoice.setPatientId(patientId); invoice.setAppointmentId(appointmentId); invoice.setTotalAmount(amount);
        invoice.setCurrency(currency == null || currency.isBlank() ? "INR" : currency.toUpperCase());
        invoice.setDescription(description); invoice.setDueDate(dueDate); invoice.setStatus(InvoiceStatus.PENDING);
        return mapper.toResponse(invoices.save(invoice));
    }

    @Override public boolean isAutoInvoiceEnabled() { return autoInvoice && defaultAmount.compareTo(BigDecimal.ZERO) > 0; }
    @Override public BigDecimal getDefaultAmount() { return defaultAmount; }
    private Invoice find(UUID id) { return invoices.findById(id).orElseThrow(() -> new InvoiceNotFoundException(id)); }
}
