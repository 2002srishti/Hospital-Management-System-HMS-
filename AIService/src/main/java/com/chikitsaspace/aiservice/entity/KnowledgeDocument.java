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
@Table(name = "knowledge_documents")
public class KnowledgeDocument {
    @Id
    private UUID id;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false, length = 100)
    private String category;

    @Column(name = "source_name", nullable = false, length = 255)
    private String sourceName;

    @Column(name = "uploaded_by", nullable = false, length = 255)
    private String uploadedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private KnowledgeDocumentStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected KnowledgeDocument() {
    }

    public KnowledgeDocument(String title, String category, String sourceName, String uploadedBy) {
        this.id = UUID.randomUUID();
        this.title = title;
        this.category = category;
        this.sourceName = sourceName;
        this.uploadedBy = uploadedBy;
        this.status = KnowledgeDocumentStatus.INDEXING;
        this.createdAt = Instant.now();
    }

    public void markActive() { this.status = KnowledgeDocumentStatus.ACTIVE; }
    public void markFailed() { this.status = KnowledgeDocumentStatus.FAILED; }
    public UUID getId() { return id; }
    public String getTitle() { return title; }
    public String getCategory() { return category; }
    public String getSourceName() { return sourceName; }
    public String getUploadedBy() { return uploadedBy; }
    public KnowledgeDocumentStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
