
package com.tomato.live.service;
import org.springframework.data.redis.core.RedisTemplate;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.geo.Circle;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResult;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.geo.Metrics;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.tomato.live.entity.Order;
import com.tomato.live.entity.OrderStatus;
import com.tomato.live.entity.Rider;
import com.tomato.live.repository.OrderRepository;
import com.tomato.live.repository.RiderRepository;
import org.springframework.data.redis.core.StringRedisTemplate;
@Service
public class RiderLocationService {

    private static final String RIDER_GEO_KEY = "riders:locations";

    private final StringRedisTemplate redisTemplate;
    private final RiderRepository riderRepository;
    private final OrderRepository orderRepository;
    private final OrderTrackingService orderTrackingService;

    public RiderLocationService(
        StringRedisTemplate redisTemplate,
            RiderRepository riderRepository,
            OrderRepository orderRepository,
            OrderTrackingService orderTrackingService) {

        this.redisTemplate = redisTemplate;
        this.riderRepository = riderRepository;
        this.orderRepository = orderRepository;
        this.orderTrackingService = orderTrackingService;
    }

    @Transactional
    public Instant updateLocation(
            UUID riderId,
            Double latitude,
            Double longitude) {

        Rider rider = riderRepository.findById(riderId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Rider not found"));

        Instant updatedAt = Instant.now();

        rider.setLastLocationUpdate(updatedAt);
        rider.setAvailable(true);

        redisTemplate.opsForGeo().add(
                RIDER_GEO_KEY,
                new Point(longitude, latitude),
                riderId.toString());

        List<Order> activeOrders =
                orderRepository.findByAssignedRiderIdAndStatusIn(
                        riderId,
                        List.of(
                                OrderStatus.READY,
                                OrderStatus.PICKED_UP
                        )
                );

        for (Order order : activeOrders) {

            UUID orderId = order.getId();

            Map<String, Object> locationData = Map.of(
                    "orderId", orderId,
                    "riderId", riderId,
                    "latitude", latitude,
                    "longitude", longitude,
                    "updatedAt", updatedAt
            );

            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            orderTrackingService.publish(
                                    orderId,
                                    "rider-location",
                                    locationData
                            );
                        }
                    }
            );
        }

        return updatedAt;
    }

    public List<GeoResult<RedisGeoCommands.GeoLocation<String>>> findNearbyRiders(
            Double latitude,
            Double longitude,
            double radiusKm) {

        GeoResults<RedisGeoCommands.GeoLocation<String>> results =
                redisTemplate.opsForGeo().radius(
                        RIDER_GEO_KEY,
                        new Circle(
                                new Point(longitude, latitude),
                                new Distance(radiusKm, Metrics.KILOMETERS)
                        ),
                        RedisGeoCommands.GeoRadiusCommandArgs
                                .newGeoRadiusArgs()
                                .includeDistance()
                                .sortAscending()
                );

        return results == null
                ? List.of()
                : results.getContent();
    }

    public Point getRiderLocation(UUID riderId) {
        List<Point> positions = redisTemplate.opsForGeo()
                .position(RIDER_GEO_KEY, riderId.toString());

        if (positions == null || positions.isEmpty()) {
            return null;
        }

        return positions.get(0);
    }

    public void removeLocation(UUID riderId) {

        redisTemplate.opsForZSet().remove(
                RIDER_GEO_KEY,
                riderId.toString());
    }
}
