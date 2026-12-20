package com.chikitsaspace.billingservice.repository;

import com.chikitsaspace.billingservice.entity.Payment;
import java.util.UUID;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.chikitsaspace.billingservice.enums.PaymentStatus;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    java.util.Optional<Payment> findByIdempotencyKey(String idempotencyKey);
    java.util.Optional<Payment> findByGatewayReference(String gatewayReference);
    List<Payment> findByPatientIdOrderByCreatedAtDesc(UUID patientId);
    List<Payment> findByInvoiceIdOrderByCreatedAtDesc(UUID invoiceId);
    boolean existsByInvoiceIdAndStatusIn(UUID invoiceId, java.util.Collection<PaymentStatus> statuses);
}
