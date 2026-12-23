package com.chikitsaspace.aiservice.dto;

import com.chikitsaspace.aiservice.entity.ReportStatus;
import java.time.Instant;
import java.util.UUID;

public record MedicalReportResponse(
        UUID id,
        UUID patientId,
        String fileName,
        ReportStatus status,
        MedicalReportSummary summary,
        Instant createdAt,
        String reviewedBy,
        Instant reviewedAt,
        String reviewNote,
        boolean externalProcessingConsent) {
}
