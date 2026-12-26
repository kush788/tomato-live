
package com.tomato.live.service;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.geo.Point;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tomato.live.dto.EtaResponse;
import com.tomato.live.entity.Order;
import com.tomato.live.entity.OrderStatus;
import com.tomato.live.entity.Restaurant;
import com.tomato.live.repository.OrderRepository;
import com.tomato.live.repository.RestaurantRepository;

@Service
public class EtaService {

    private static final double AVERAGE_SPEED_KMH = 20.0;

    private final OrderRepository orderRepository;
    private final RestaurantRepository restaurantRepository;
    private final RiderLocationService riderLocationService;

    public EtaService(
            OrderRepository orderRepository,
            RestaurantRepository restaurantRepository,
            RiderLocationService riderLocationService) {
        this.orderRepository = orderRepository;
        this.restaurantRepository = restaurantRepository;
        this.riderLocationService = riderLocationService;
    }

    @Transactional(readOnly = true)
    public EtaResponse calculateEta(UUID orderId) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Order not found"));

        UUID riderId = order.getAssignedRiderId();

        if (riderId == null) {
            return new EtaResponse(
                    orderId, order.getStatus(),
                    null, null, null, "RIDER_NOT_ASSIGNED");
        }

        Point riderLocation =
                riderLocationService.getRiderLocation(riderId);

        if (riderLocation == null) {
            return new EtaResponse(
                    orderId, order.getStatus(),
                    null, null, null, "RIDER_LOCATION_UNAVAILABLE");
        }

        double destinationLatitude;
        double destinationLongitude;
        String destination;

        if (order.getStatus() == OrderStatus.READY) {

            Restaurant restaurant = restaurantRepository
                    .findById(order.getRestaurantId())
                    .orElseThrow(() ->
                            new IllegalArgumentException("Restaurant not found"));

            destinationLatitude = restaurant.getLatitude();
            destinationLongitude = restaurant.getLongitude();
            destination = "RESTAURANT";

        } else if (order.getStatus() == OrderStatus.PICKED_UP) {

            if (order.getDeliveryLatitude() == null
                    || order.getDeliveryLongitude() == null) {
                return new EtaResponse(
                        orderId, order.getStatus(),
                        null, null, null, "DELIVERY_LOCATION_UNAVAILABLE");
            }

            destinationLatitude = order.getDeliveryLatitude();
            destinationLongitude = order.getDeliveryLongitude();
            destination = "CUSTOMER";

        } else {
            return new EtaResponse(
                    orderId, order.getStatus(),
                    null, null, null, "ETA_NOT_AVAILABLE_FOR_CURRENT_STATUS");
        }

        double distanceKm = calculateDistanceKm(
                riderLocation.getY(),
                riderLocation.getX(),
                destinationLatitude,
                destinationLongitude);

        int etaMinutes = Math.max(1,
                (int) Math.ceil(distanceKm / AVERAGE_SPEED_KMH * 60));

        Instant estimatedArrivalAt =
                Instant.now().plusSeconds(etaMinutes * 60L);

        return new EtaResponse(
                orderId,
                order.getStatus(),
                etaMinutes,
                Math.round(distanceKm * 100.0) / 100.0,
                estimatedArrivalAt,
                destination);
    }

    private double calculateDistanceKm(
            double latitude1, double longitude1,
            double latitude2, double longitude2) {

        double earthRadiusKm = 6371.0;

        double latDistance = Math.toRadians(latitude2 - latitude1);
        double lonDistance = Math.toRadians(longitude2 - longitude1);

        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(latitude1))
                * Math.cos(Math.toRadians(latitude2))
                * Math.sin(lonDistance / 2)
                * Math.sin(lonDistance / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return earthRadiusKm * c;
    }
}
