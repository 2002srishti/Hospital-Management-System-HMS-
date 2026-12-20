package com.chikitsaspace.billingservice.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import com.chikitsaspace.billingservice.enums.InvoiceStatus;

@Entity
@Table(name = "invoices")
public class Invoice extends BaseEntity {
    @Column(nullable = false, unique = true, length = 40) private String invoiceNumber;
    @Column(nullable = false) private UUID patientId;
    @Column(nullable = false, unique = true) private UUID appointmentId;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal totalAmount;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal paidAmount = BigDecimal.ZERO;
    @Column(nullable = false, length = 3) private String currency = "INR";
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24) private InvoiceStatus status = InvoiceStatus.DRAFT;
    @Column(length = 1000) private String description;
    private LocalDate dueDate;

    public String getInvoiceNumber() { return invoiceNumber; }
    public void setInvoiceNumber(String v) { invoiceNumber = v; }
    public UUID getPatientId() { return patientId; }
    public void setPatientId(UUID v) { patientId = v; }
    public UUID getAppointmentId() { return appointmentId; }
    public void setAppointmentId(UUID v) { appointmentId = v; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal v) { totalAmount = v; }
    public BigDecimal getPaidAmount() { return paidAmount; }
    public void setPaidAmount(BigDecimal v) { paidAmount = v; }
    public String getCurrency() { return currency; }
    public void setCurrency(String v) { currency = v; }
    public InvoiceStatus getStatus() { return status; }
    public void setStatus(InvoiceStatus v) { status = v; }
    public String getDescription() { return description; }
    public void setDescription(String v) { description = v; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate v) { dueDate = v; }
}
