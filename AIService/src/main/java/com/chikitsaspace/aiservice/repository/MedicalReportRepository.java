package com.chikitsaspace.aiservice.repository;

import com.chikitsaspace.aiservice.entity.MedicalReport;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MedicalReportRepository extends JpaRepository<MedicalReport, UUID> {
    List<MedicalReport> findByOwnerSubjectOrderByCreatedAtDesc(String ownerSubject);
    List<MedicalReport> findByStatusOrderByCreatedAtAsc(com.chikitsaspace.aiservice.entity.ReportStatus status);
    List<MedicalReport> findByStatusInOrderByCreatedAtAsc(Collection<com.chikitsaspace.aiservice.entity.ReportStatus> statuses);
    long countByStatus(com.chikitsaspace.aiservice.entity.ReportStatus status);
    Optional<MedicalReport> findByIdAndOwnerSubject(UUID id, String ownerSubject);
}
