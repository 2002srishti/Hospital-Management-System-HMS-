package com.chikitsaspace.prescriptionservice.repository;

import com.chikitsaspace.prescriptionservice.entity.PrescriptionOutboxEvent;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PrescriptionOutboxRepository extends JpaRepository<PrescriptionOutboxEvent, UUID> {
    @Query(value = "select * from prescription_outbox_events where published_at is null " +
            "order by created_at limit 50 for update skip locked", nativeQuery = true)
    List<PrescriptionOutboxEvent> lockPendingForPublish();
}
