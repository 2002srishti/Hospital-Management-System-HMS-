package com.chikitsaspace.appointmentservice.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;
import com.chikitsaspace.appointmentservice.enums.AppointmentStatus;
import com.chikitsaspace.appointmentservice.enums.AppointmentType;
import com.chikitsaspace.appointmentservice.enums.CancellationReason;

@Entity
@Table(name = "appointments")
public class Appointment extends BaseEntity {
    @Column(nullable = false) private UUID patientId;
    @Column(nullable = false) private UUID doctorId;
    @Column(nullable = false) private UUID departmentId;
    @Column(nullable = false) private LocalDate appointmentDate;
    @Column(nullable = false) private LocalTime startTime;
    @Column(nullable = false) private LocalTime endTime;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24) private AppointmentType appointmentType;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24) private AppointmentStatus status;
    @Enumerated(EnumType.STRING) @Column(length = 32) private CancellationReason cancellationReason;
    @Column(length = 1000) private String reason;

    public UUID getPatientId() { return patientId; }
    public void setPatientId(UUID v) { patientId = v; }
    public UUID getDoctorId() { return doctorId; }
    public void setDoctorId(UUID v) { doctorId = v; }
    public UUID getDepartmentId() { return departmentId; }
    public void setDepartmentId(UUID v) { departmentId = v; }
    public LocalDate getAppointmentDate() { return appointmentDate; }
    public void setAppointmentDate(LocalDate v) { appointmentDate = v; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime v) { startTime = v; }
    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime v) { endTime = v; }
    public AppointmentType getAppointmentType() { return appointmentType; }
    public void setAppointmentType(AppointmentType v) { appointmentType = v; }
    public AppointmentStatus getStatus() { return status; }
    public void setStatus(AppointmentStatus v) { status = v; }
    public CancellationReason getCancellationReason() { return cancellationReason; }
    public void setCancellationReason(CancellationReason v) { cancellationReason = v; }
    public String getReason() { return reason; }
    public void setReason(String v) { reason = v; }
}
