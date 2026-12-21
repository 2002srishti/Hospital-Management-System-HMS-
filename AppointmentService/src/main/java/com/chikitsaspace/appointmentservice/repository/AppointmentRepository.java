package com.chikitsaspace.appointmentservice.repository;

import com.chikitsaspace.appointmentservice.entity.Appointment;
import com.chikitsaspace.appointmentservice.enums.AppointmentStatus;
import java.util.UUID;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {
    boolean existsByPatientIdAndDoctorId(UUID patientId, UUID doctorId);
    boolean existsByDoctorIdAndAppointmentDateAndStatusNotAndStartTimeLessThanAndEndTimeGreaterThan(
            UUID doctorId, LocalDate date, AppointmentStatus ignoredStatus, LocalTime requestedEnd, LocalTime requestedStart);
    @Query("select case when count(a) > 0 then true else false end from Appointment a " +
            "where a.doctorId = :doctorId and a.appointmentDate = :date and a.status <> :cancelled " +
            "and a.id <> :ignoreId and a.startTime < :endTime and a.endTime > :startTime")
    boolean hasOverlap(@Param("doctorId") UUID doctorId, @Param("date") LocalDate date,
            @Param("cancelled") AppointmentStatus cancelled, @Param("ignoreId") UUID ignoreId,
            @Param("startTime") LocalTime startTime, @Param("endTime") LocalTime endTime);
    List<Appointment> findByPatientIdOrderByAppointmentDateDescStartTimeDesc(UUID patientId);
    List<Appointment> findByDoctorIdOrderByAppointmentDateDescStartTimeDesc(UUID doctorId);
    List<Appointment> findByAppointmentDateOrderByStartTime(LocalDate date);

    @Query("select a from Appointment a where (:patientId is null or a.patientId = :patientId) " +
            "and (:doctorId is null or a.doctorId = :doctorId) and (:status is null or a.status = :status) " +
            "and (:fromDate is null or a.appointmentDate >= :fromDate) and (:toDate is null or a.appointmentDate <= :toDate) " +
            "order by a.appointmentDate, a.startTime")
    List<Appointment> search(@Param("patientId") UUID patientId, @Param("doctorId") UUID doctorId,
            @Param("status") AppointmentStatus status, @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate);
}
