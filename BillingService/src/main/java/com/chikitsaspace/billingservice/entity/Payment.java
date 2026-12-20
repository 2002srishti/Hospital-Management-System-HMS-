package com.chikitsaspace.billingservice.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import com.chikitsaspace.billingservice.enums.PaymentMethod;
import com.chikitsaspace.billingservice.enums.PaymentStatus;

@Entity
@Table(name = "payments")
public class Payment extends BaseEntity {
    @Column(nullable = false) private UUID invoiceId;
    @Column(nullable = false) private UUID patientId;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal amount;
    @Column(nullable = false, length = 3) private String currency;
    @Column(nullable = false, length = 40) private String provider;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24) private PaymentMethod method;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24) private PaymentStatus status;
    @Column(nullable = false, unique = true, length = 120) private String idempotencyKey;
    @Column(unique = true, length = 120) private String gatewayReference;
    @Column(length = 1000) private String checkoutUrl;

    public UUID getInvoiceId() { return invoiceId; }
    public void setInvoiceId(UUID v) { invoiceId = v; }
    public UUID getPatientId() { return patientId; }
    public void setPatientId(UUID v) { patientId = v; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal v) { amount = v; }
    public String getCurrency() { return currency; }
    public void setCurrency(String v) { currency = v; }
    public String getProvider() { return provider; }
    public void setProvider(String v) { provider = v; }
    public PaymentMethod getMethod() { return method; }
    public void setMethod(PaymentMethod v) { method = v; }
    public PaymentStatus getStatus() { return status; }
    public void setStatus(PaymentStatus v) { status = v; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String v) { idempotencyKey = v; }
    public String getGatewayReference() { return gatewayReference; }
    public void setGatewayReference(String v) { gatewayReference = v; }
    public String getCheckoutUrl() { return checkoutUrl; }
    public void setCheckoutUrl(String v) { checkoutUrl = v; }
}
