
package com.tomato.live.service;

import java.time.Instant;
import java.util.List;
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

import com.tomato.live.entity.Rider;
import com.tomato.live.repository.RiderRepository;

@Service
public class RiderLocationService {

    private static final String RIDER_GEO_KEY = "riders:locations";

    private final RedisTemplate<String, String> redisTemplate;
    private final RiderRepository riderRepository;

    public RiderLocationService(
            RedisTemplate<String, String> redisTemplate,
            RiderRepository riderRepository) {

        this.redisTemplate = redisTemplate;
        this.riderRepository = riderRepository;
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

    public void removeLocation(UUID riderId) {

        redisTemplate.opsForZSet().remove(
                RIDER_GEO_KEY,
                riderId.toString());
    }
}
