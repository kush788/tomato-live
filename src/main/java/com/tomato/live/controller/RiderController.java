
package com.tomato.live.controller;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

import com.tomato.live.dto.RiderLocationResponse;
import com.tomato.live.dto.RiderOffersResponse;
import com.tomato.live.dto.UpdateRiderLocationRequest;
import com.tomato.live.service.RiderLocationService;
import com.tomato.live.service.RiderOfferAcceptanceService;

@RestController
@RequestMapping("/api/riders")
public class RiderController {

    private final RiderLocationService riderLocationService;
    private final RiderOfferAcceptanceService offerAcceptanceService;

    public RiderController(
            RiderLocationService riderLocationService,
            RiderOfferAcceptanceService offerAcceptanceService) {

        this.riderLocationService = riderLocationService;
        this.offerAcceptanceService = offerAcceptanceService;
    }

    @PostMapping("/{id}/location")
    public ResponseEntity<RiderLocationResponse> updateLocation(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateRiderLocationRequest request) {

        var updatedAt = riderLocationService.updateLocation(
                id,
                request.getLatitude(),
                request.getLongitude());

        RiderLocationResponse response = new RiderLocationResponse(
                id,
                request.getLatitude(),
                request.getLongitude(),
                updatedAt);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/offers")
    public ResponseEntity<RiderOffersResponse> getOffers(
            @PathVariable UUID id) {

        RiderOffersResponse response = new RiderOffersResponse(
                offerAcceptanceService.getPendingOffers(id)
        );

        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/{id}/offers/{offerId}/accept")
    public ResponseEntity<Void> acceptOffer(
            @PathVariable UUID id,
            @PathVariable UUID offerId) {

        offerAcceptanceService.acceptOffer(id, offerId);

        return ResponseEntity.noContent().build();
    }
}
