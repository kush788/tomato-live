
package com.tomato.live.entity;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.ColumnTransformer;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "dispatch_outbox")
public class DispatchOutbox {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "processing_started_at")
    private Instant processingStartedAt;

    @Column(name = "processing_token")
    private UUID processingToken;

    @Column(name = "aggregate_id", nullable = false)
    private UUID aggregateId;

    @Column(name = "event_type", nullable = false, length = 100)
    private String eventType;

    @Column(name = "payload", nullable = false, columnDefinition = "jsonb")
    @ColumnTransformer(
        read = "payload::text",
        write = "?::jsonb"
    )
    private String payload;

    @Column(name = "status", nullable = false, length = 20)
    private String status = "PENDING";

    @Column(name = "attempts", nullable = false)
    private Integer attempts = 0;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "processed_at")
    private Instant processedAt;

    @Column(name = "next_attempt_at")
    private Instant nextAttemptAt;

    protected DispatchOutbox() {
    }

    public DispatchOutbox(
            UUID id,
            UUID aggregateId,
            String eventType,
            String payload) {

        this.id = id;
        this.aggregateId = aggregateId;
        this.eventType = eventType;
        this.payload = payload;
        this.nextAttemptAt = Instant.now();
    }

    public void markProcessing() {
        this.status = "PROCESSING";
        this.attempts++;
        this.processingStartedAt = Instant.now();
        this.processingToken = UUID.randomUUID();
    }

    public void markCompleted() {
        this.status = "COMPLETED";
        this.processedAt = Instant.now();
        this.processingStartedAt = null;
        this.processingToken = null;
    }

    public void scheduleRetry(Instant retryAt) {
        this.status = "PENDING";
        this.nextAttemptAt = retryAt;
        this.processingStartedAt = null;
        this.processingToken = null;
    }

    public void markFailed() {
        this.status = "FAILED";
        this.processedAt = Instant.now();
        this.processingStartedAt = null;
        this.processingToken = null;
    }

    public UUID getId() {
        return id;
    }

    public UUID getAggregateId() {
        return aggregateId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getPayload() {
        return payload;
    }

    public String getStatus() {
        return status;
    }

    public Integer getAttempts() {
        return attempts;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }

    public Instant getNextAttemptAt() {
        return nextAttemptAt;
    }

    public UUID getProcessingToken() {
        return processingToken;
    }
}
