package com.chikitsaspace.aiservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ai_messages")
public class AiMessage {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conversation_id", nullable = false)
    private AiConversation conversation;

    @Column(nullable = false, length = 16)
    private String role;

    @Column(nullable = false, columnDefinition = "text")
    private String content;

    @Column(name = "external_processing_consent", nullable = false)
    private boolean externalProcessingConsent;

    @Column(name = "citations_json", nullable = false, columnDefinition = "text")
    private String citationsJson;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected AiMessage() {
    }

    public AiMessage(
            AiConversation conversation,
            String role,
            String content,
            String citationsJson,
            boolean externalProcessingConsent) {
        this.id = UUID.randomUUID();
        this.conversation = conversation;
        this.role = role;
        this.content = content;
        this.citationsJson = citationsJson;
        this.externalProcessingConsent = externalProcessingConsent;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public AiConversation getConversation() { return conversation; }
    public String getRole() { return role; }
    public String getContent() { return content; }
    public boolean isExternalProcessingConsent() { return externalProcessingConsent; }
    public String getCitationsJson() { return citationsJson; }
    public Instant getCreatedAt() { return createdAt; }
}
