package com.chikitsaspace.billingservice.repository;

import com.chikitsaspace.billingservice.entity.Invoice;
import java.util.UUID;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {
    List<Invoice> findByPatientIdOrderByCreatedAtDesc(UUID patientId);
    java.util.Optional<Invoice> findByAppointmentId(UUID appointmentId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Invoice i where i.id = :id")
    java.util.Optional<Invoice> findByIdForUpdate(@Param("id") UUID id);
}
