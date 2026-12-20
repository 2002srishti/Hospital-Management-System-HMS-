package com.chikitsaspace.prescriptionservice.repository;

import com.chikitsaspace.prescriptionservice.entity.PrescriptionItem;
import java.util.UUID;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PrescriptionItemRepository extends JpaRepository<PrescriptionItem, UUID> {
    List<PrescriptionItem> findByPrescription_IdOrderByCreatedAtAsc(UUID prescriptionId);
}
