
package com.tomato.live.dto;

import java.time.Instant;
import java.util.UUID;

import com.tomato.live.entity.OrderStatus;

public class EtaResponse {

    private UUID orderId;
    private OrderStatus status;
    private Integer etaMinutes;
    private Double distanceKm;
    private Instant estimatedArrivalAt;
    private String destination;

    public EtaResponse(UUID orderId, OrderStatus status,
                       Integer etaMinutes, Double distanceKm,
                       Instant estimatedArrivalAt, String destination) {
        this.orderId = orderId;
        this.status = status;
        this.etaMinutes = etaMinutes;
        this.distanceKm = distanceKm;
        this.estimatedArrivalAt = estimatedArrivalAt;
        this.destination = destination;
    }

    public UUID getOrderId() {
        return orderId;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public Integer getEtaMinutes() {
        return etaMinutes;
    }

    public Double getDistanceKm() {
        return distanceKm;
    }

    public Instant getEstimatedArrivalAt() {
        return estimatedArrivalAt;
    }

    public String getDestination() {
        return destination;
    }
}
