
package com.tomato.live.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "rider_offers")
public class RiderOffer {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @Column(name = "rider_id", nullable = false)
    private UUID riderId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private RiderOfferStatus status = RiderOfferStatus.PENDING;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    protected RiderOffer() {
    }

    public RiderOffer(UUID id, UUID orderId, UUID riderId,
                      Instant expiresAt) {
        this.id = id;
        this.orderId = orderId;
        this.riderId = riderId;
        this.expiresAt = expiresAt;
        this.status = RiderOfferStatus.PENDING;
    }

    public UUID getId() {
        return id;
    }

    public UUID getOrderId() {
        return orderId;
    }

    public UUID getRiderId() {
        return riderId;
    }

    public RiderOfferStatus getStatus() {
        return status;
    }

    public void setStatus(RiderOfferStatus status) {
        this.status = status;
    }
    
    public void reopen(Instant newExpiryTime) {
        if (this.status != RiderOfferStatus.EXPIRED) {
            throw new IllegalStateException(
                    "Only expired offers can be reopened");
        }

        this.status = RiderOfferStatus.PENDING;
        this.expiresAt = newExpiryTime;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
