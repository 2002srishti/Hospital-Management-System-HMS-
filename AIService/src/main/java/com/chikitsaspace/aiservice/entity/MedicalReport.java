package com.chikitsaspace.aiservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "medical_reports")
public class MedicalReport {
    @Id
    private UUID id;

    @Column(name = "patient_id", nullable = false)
    private UUID patientId;

    @Column(name = "owner_subject", nullable = false, length = 255)
    private String ownerSubject;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "content_type", nullable = false, length = 150)
    private String contentType;

    @Column(name = "extracted_text", nullable = false, columnDefinition = "text")
    private String extractedText;

    @Column(name = "external_processing_consent", nullable = false)
    private boolean externalProcessingConsent;

    @Column(name = "summary_json", columnDefinition = "text")
    private String summaryJson;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ReportStatus status;

    @Column(name = "reviewed_by", length = 255)
    private String reviewedBy;

    @Column(name = "review_note", columnDefinition = "text")
    private String reviewNote;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    protected MedicalReport() {
    }

    public MedicalReport(
            UUID patientId,
            String ownerSubject,
            String fileName,
            String contentType,
            String extractedText,
            boolean externalProcessingConsent) {
        this.id = UUID.randomUUID();
        this.patientId = patientId;
        this.ownerSubject = ownerSubject;
        this.fileName = fileName;
        this.contentType = contentType;
        this.extractedText = extractedText;
        this.externalProcessingConsent = externalProcessingConsent;
        this.status = ReportStatus.PENDING_SUMMARY;
        this.createdAt = Instant.now();
    }

    public void setSummary(String summaryJson) {
        this.summaryJson = summaryJson;
        this.status = ReportStatus.PENDING_REVIEW;
    }

    public void markFailed() {
        this.status = ReportStatus.FAILED;
    }

    public void review(boolean approved, String reviewer, String note) {
        if (status != ReportStatus.PENDING_REVIEW) {
            throw new IllegalStateException("Only summaries awaiting review can be reviewed");
        }
        this.status = approved ? ReportStatus.APPROVED : ReportStatus.REJECTED;
        this.reviewedBy = reviewer;
        this.reviewNote = note;
        this.reviewedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getPatientId() { return patientId; }
    public String getOwnerSubject() { return ownerSubject; }
    public String getFileName() { return fileName; }
    public String getContentType() { return contentType; }
    public String getExtractedText() { return extractedText; }
    public boolean isExternalProcessingConsent() { return externalProcessingConsent; }
    public String getSummaryJson() { return summaryJson; }
    public ReportStatus getStatus() { return status; }
    public String getReviewedBy() { return reviewedBy; }
    public String getReviewNote() { return reviewNote; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getReviewedAt() { return reviewedAt; }
}
