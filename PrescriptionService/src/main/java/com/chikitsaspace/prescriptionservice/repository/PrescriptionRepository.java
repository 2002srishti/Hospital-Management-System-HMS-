package com.chikitsaspace.prescriptionservice.repository;

import com.chikitsaspace.prescriptionservice.entity.Prescription;
import java.util.UUID;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PrescriptionRepository extends JpaRepository<Prescription, UUID> {
    boolean existsByPatientIdAndDoctorId(UUID patientId, UUID doctorId);
    List<Prescription> findByPatientIdOrderByCreatedAtDesc(UUID patientId);
    List<Prescription> findByDoctorIdOrderByCreatedAtDesc(UUID doctorId);
    java.util.Optional<Prescription> findByAppointmentId(UUID appointmentId);
    @Query("select p from Prescription p where (:patientId is null or p.patientId = :patientId) " +
            "and (:doctorId is null or p.doctorId = :doctorId) and (:appointmentId is null or p.appointmentId = :appointmentId) " +
            "order by p.createdAt desc")
    List<Prescription> search(@Param("patientId") UUID patientId, @Param("doctorId") UUID doctorId,
            @Param("appointmentId") UUID appointmentId);
}
