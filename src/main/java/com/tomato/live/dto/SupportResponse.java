package com.tomato.live.dto;

import java.util.UUID;

public class SupportResponse {

    private UUID orderId;
    private String answer;

    public SupportResponse(UUID orderId, String answer) {
        this.orderId = orderId;
        this.answer = answer;
    }

    public UUID getOrderId() {
        return orderId;
    }

    public String getAnswer() {
        return answer;
    }
}
