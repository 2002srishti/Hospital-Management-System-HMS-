package com.chikitsaspace.appointmentservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "outbox_events")
public class OutboxEvent extends BaseEntity {
    @Column(nullable = false, length = 80) private String eventType;
    @Column(nullable = false, columnDefinition = "TEXT") private String payload;
    private Instant publishedAt;
    @Column(nullable = false) private int attempts;

    public String getEventType() { return eventType; }
    public void setEventType(String v) { eventType = v; }
    public String getPayload() { return payload; }
    public void setPayload(String v) { payload = v; }
    public Instant getPublishedAt() { return publishedAt; }
    public void setPublishedAt(Instant v) { publishedAt = v; }
    public int getAttempts() { return attempts; }
    public void setAttempts(int v) { attempts = v; }
}
