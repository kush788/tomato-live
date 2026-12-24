package com.tomato.live.service;
import com.tomato.live.entity.RiderOffer;
import com.tomato.live.repository.RestaurantRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.geo.GeoResult;
import org.springframework.data.redis.connection.RedisGeoCommands;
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
public class DispatchService {

    private static final double SEARCH_RADIUS_KM = 10.0;
    private static final int OFFER_TIMEOUT_SECONDS = 30;
    

    private static final List<OrderStatus> ACTIVE_STATUSES = List.of(
            OrderStatus.ACCEPTED,
            OrderStatus.READY,
            OrderStatus.PICKED_UP
    );

    private final RiderLocationService riderLocationService;
    private final RiderRepository riderRepository;
    private final RiderOfferRepository riderOfferRepository;
    private final OrderRepository orderRepository;
    private final RestaurantRepository restaurantRepository;
    
    public DispatchService(
            RiderLocationService riderLocationService,
            RiderRepository riderRepository,
            RiderOfferRepository riderOfferRepository,
            OrderRepository orderRepository,
            RestaurantRepository restaurantRepository) {

        this.riderLocationService = riderLocationService;
        this.riderRepository = riderRepository;
        this.riderOfferRepository = riderOfferRepository;
        this.orderRepository = orderRepository;
        this.restaurantRepository = restaurantRepository;
    }

    @Transactional
    public boolean dispatchOrder(UUID orderId) {

        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Order not found"));

        if (order.getStatus() != OrderStatus.READY
                || order.getAssignedRiderId() != null) {
            return true;
        }

        if (riderOfferRepository.existsByOrderIdAndStatus(
                orderId, RiderOfferStatus.PENDING)) {
            return true;
        }

        var restaurant = restaurantRepository.findById(order.getRestaurantId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Restaurant not found"));

        List<GeoResult<RedisGeoCommands.GeoLocation<String>>> nearbyRiders =
                riderLocationService.findNearbyRiders(
                        restaurant.getLatitude(),
                        restaurant.getLongitude(),
                        SEARCH_RADIUS_KM);

        Instant now = Instant.now();
        Instant locationCutoff = now.minusSeconds(60);

        for (GeoResult<RedisGeoCommands.GeoLocation<String>> result : nearbyRiders) {

            UUID riderId = UUID.fromString(result.getContent().getName());

            Rider rider = riderRepository.findById(riderId)
                    .orElse(null);

            if (rider == null) {
                continue;
            }

            if (!Boolean.TRUE.equals(rider.getAvailable())) {
                continue;
            }

            if (rider.getLastLocationUpdate() == null
                    || rider.getLastLocationUpdate().isBefore(locationCutoff)) {
                continue;
            }

            Optional<RiderOffer> existingOffer =
                    riderOfferRepository.findByOrderIdAndRiderId(orderId, riderId);

            if (existingOffer.isPresent()) {
                RiderOffer previousOffer = existingOffer.get();

                if (previousOffer.getStatus() == RiderOfferStatus.EXPIRED) {
                    previousOffer.reopen(
                            now.plusSeconds(OFFER_TIMEOUT_SECONDS));
                    return true;
                }

                continue;
            }

            long activeOrders = orderRepository.countByAssignedRiderIdAndStatusIn(
                    riderId, ACTIVE_STATUSES);

            if (activeOrders >= rider.getCapacity()) {
                continue;
            }

            RiderOffer offer = new RiderOffer(
                    UUID.randomUUID(),
                    orderId,
                    riderId,
                    now.plusSeconds(OFFER_TIMEOUT_SECONDS)
            );

            riderOfferRepository.save(offer);

            System.out.println("Offer created for rider: " + riderId);

            return true;
        }

        return false;
    }
}
