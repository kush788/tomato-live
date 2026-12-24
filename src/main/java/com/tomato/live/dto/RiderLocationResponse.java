package com.tomato.live.dto;

import java.time.Instant;
import java.util.UUID;

public class RiderLocationResponse {

    private UUID riderId;
    private Double latitude;
    private Double longitude;
    private Instant updatedAt;

    public RiderLocationResponse(
            UUID riderId,
            Double latitude,
            Double longitude,
            Instant updatedAt) {
        this.riderId = riderId;
        this.latitude = latitude;
        this.longitude = longitude;
        this.updatedAt = updatedAt;
    }

    public UUID getRiderId() {
        return riderId;
    }

    public Double getLatitude() {
        return latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}