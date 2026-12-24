package com.tomato.live.dto;

import java.util.UUID;

public class RiderOfferResponse {

    private UUID offer_id;
    private UUID order_id;

    public RiderOfferResponse(UUID offerId, UUID orderId) {
        this.offer_id = offerId;
        this.order_id = orderId;
    }

    public UUID getOffer_id() {
        return offer_id;
    }

    public UUID getOrder_id() {
        return order_id;
    }
}