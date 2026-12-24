
package com.tomato.live.service;
import com.tomato.live.dto.RiderOfferResponse;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tomato.live.entity.Order;
import com.tomato.live.entity.OrderStatus;
import com.tomato.live.entity.Rider;
import com.tomato.live.entity.RiderOffer;
import com.tomato.live.entity.RiderOfferStatus;
import com.tomato.live.repository.OrderRepository;
import com.tomato.live.repository.RiderOfferRepository;
import com.tomato.live.repository.RiderRepository;

@Service
public class RiderOfferAcceptanceService {

	private static final long MAX_LOCATION_AGE_SECONDS = 60;
    private static final List<OrderStatus> ACTIVE_STATUSES =
            List.of(
                    OrderStatus.ACCEPTED,
                    OrderStatus.READY,
                    OrderStatus.PICKED_UP
            );

    private final RiderRepository riderRepository;
    private final RiderOfferRepository offerRepository;
    private final OrderRepository orderRepository;
    private final PaymentService paymentService;

    public RiderOfferAcceptanceService(
            RiderRepository riderRepository,
            RiderOfferRepository offerRepository,
            OrderRepository orderRepository,
            PaymentService paymentService) {

        this.riderRepository = riderRepository;
        this.offerRepository = offerRepository;
        this.orderRepository = orderRepository;
        this.paymentService = paymentService;
    }

    @Transactional(readOnly = true)
    public List<RiderOfferResponse> getPendingOffers(UUID riderId) {

        return offerRepository.findByRiderIdAndStatus(
                riderId,
                RiderOfferStatus.PENDING
        ).stream()
         .filter(offer -> offer.getExpiresAt().isAfter(Instant.now()))
         .map(offer -> new RiderOfferResponse(
                 offer.getId(),
                 offer.getOrderId()
         ))
         .toList();
    }
    
    @Transactional
    public void acceptOffer(UUID riderId, UUID offerId) {

        // 1. Read offer to identify its order.
        RiderOffer initialOffer = offerRepository
                .findByIdAndRiderId(offerId, riderId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Offer not found"));

        // 2. Lock rider.
        Rider rider = riderRepository.findByIdForUpdate(riderId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Rider not found"));

        if (!Boolean.TRUE.equals(rider.getAvailable())) {
            throw new IllegalStateException(
                    "Rider is not available");
        }
        
        Instant locationCutoff =
                Instant.now().minusSeconds(MAX_LOCATION_AGE_SECONDS);

        if (rider.getLastLocationUpdate() == null
                || rider.getLastLocationUpdate().isBefore(locationCutoff)) {
            throw new IllegalStateException(
                    "Rider location is stale. Please update your location.");
        }

        // 3. Lock order before locking the offer.
        Order order = orderRepository
                .findByIdForUpdate(initialOffer.getOrderId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Order not found"));

        // 4. Lock and revalidate offer.
        RiderOffer offer = offerRepository
                .findByIdAndRiderIdForUpdate(offerId, riderId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Offer not found"));

        if (!offer.getOrderId().equals(order.getId())) {
            throw new IllegalStateException(
                    "Offer order has changed");
        }

        if (offer.getStatus() != RiderOfferStatus.PENDING) {
            throw new IllegalStateException(
                    "Offer is no longer pending");
        }

        if (!offer.getExpiresAt().isAfter(Instant.now())) {
            throw new IllegalStateException("Offer has expired");
        }

        if (order.getStatus() != OrderStatus.READY) {
            throw new IllegalStateException(
                    "Order is not ready for rider assignment");
        }

        if (order.getAssignedRiderId() != null) {
            throw new IllegalStateException(
                    "Order already has an assigned rider");
        }

        // 5. Verify payment.
        if (!paymentService.isPaymentSuccessful(order.getId())) {
            throw new IllegalStateException(
                    "Payment must be successful before assignment");
        }

        // 6. Check rider capacity.
        long activeOrders =
                orderRepository.countByAssignedRiderIdAndStatusIn(
                        riderId,
                        ACTIVE_STATUSES
                );

        if (activeOrders >= rider.getCapacity()) {
            throw new IllegalStateException(
                    "Rider capacity has been reached");
        }

        // 7. Assign rider and accept offer.
        order.setAssignedRiderId(riderId);
        offer.setStatus(RiderOfferStatus.ACCEPTED);

        // 8. Cancel all competing offers for this order.
        offerRepository.cancelOtherPendingOffers(
                order.getId(),
                offer.getId(),
                RiderOfferStatus.CANCELLED,
                RiderOfferStatus.PENDING
        );
        
        
    }
}
