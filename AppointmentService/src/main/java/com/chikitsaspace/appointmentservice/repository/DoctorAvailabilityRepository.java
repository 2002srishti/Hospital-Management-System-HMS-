package com.chikitsaspace.appointmentservice.repository;

import com.chikitsaspace.appointmentservice.entity.DoctorAvailability;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DoctorAvailabilityRepository extends JpaRepository<DoctorAvailability, UUID> {
    java.util.Optional<DoctorAvailability> findById(UUID id);
    List<DoctorAvailability> findByDoctorIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(UUID doctorId);
    @Query("select a from DoctorAvailability a where a.doctorId = :doctorId and a.dayOfWeek = :day " +
            "and a.active = true and a.effectiveFrom <= :date and (a.effectiveTo is null or a.effectiveTo >= :date)")
    List<DoctorAvailability> findForDate(@Param("doctorId") UUID doctorId, @Param("day") DayOfWeek day,
            @Param("date") LocalDate date);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from DoctorAvailability a where a.doctorId = :doctorId and a.dayOfWeek = :day " +
            "and a.active = true and a.effectiveFrom <= :date and (a.effectiveTo is null or a.effectiveTo >= :date) " +
            "order by a.id")
    List<DoctorAvailability> findForDateForUpdate(@Param("doctorId") UUID doctorId, @Param("day") DayOfWeek day,
            @Param("date") LocalDate date);
}
