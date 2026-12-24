package com.tomato.live.dto;

import java.util.List;

public class RiderOffersResponse {

    private List<RiderOfferResponse> offers;

    public RiderOffersResponse(List<RiderOfferResponse> offers) {
        this.offers = offers;
    }

    public List<RiderOfferResponse> getOffers() {
        return offers;
    }
}