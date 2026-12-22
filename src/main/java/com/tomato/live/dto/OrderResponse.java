package com.tomato.live.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.tomato.live.entity.OrderStatus;

public class OrderResponse {

    private UUID id;
    private OrderStatus status;
    private BigDecimal total;
    private Instant createdAt;

    public OrderResponse(UUID id, OrderStatus status,
                         BigDecimal total, Instant createdAt) {
        this.id = id;
        this.status = status;
        this.total = total;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}