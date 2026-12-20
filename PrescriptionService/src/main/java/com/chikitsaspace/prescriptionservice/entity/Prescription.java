package com.chikitsaspace.prescriptionservice.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;
import com.chikitsaspace.prescriptionservice.enums.PrescriptionStatus;

@Entity
@Table(name = "prescriptions")
public class Prescription extends BaseEntity {
    @Column(nullable = false) private UUID patientId;
    @Column(nullable = false) private UUID doctorId;
    @Column(nullable = false, unique = true) private UUID appointmentId;
    @Column(nullable = false, length = 500) private String diagnosis;
    @Column(length = 2000) private String notes;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24) private PrescriptionStatus status = PrescriptionStatus.DRAFT;

    public UUID getPatientId() { return patientId; }
    public void setPatientId(UUID v) { patientId = v; }
    public UUID getDoctorId() { return doctorId; }
    public void setDoctorId(UUID v) { doctorId = v; }
    public UUID getAppointmentId() { return appointmentId; }
    public void setAppointmentId(UUID v) { appointmentId = v; }
    public String getDiagnosis() { return diagnosis; }
    public void setDiagnosis(String v) { diagnosis = v; }
    public String getNotes() { return notes; }
    public void setNotes(String v) { notes = v; }
    public PrescriptionStatus getStatus() { return status; }
    public void setStatus(PrescriptionStatus v) { status = v; }
}
