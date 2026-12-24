package com.tomato.live.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.tomato.live.entity.Rider;
import com.tomato.live.repository.RiderRepository;

@Component
public class RiderOfflineScheduler {

    private final RiderRepository riderRepository;
    private final RiderLocationService riderLocationService;

    public RiderOfflineScheduler(
            RiderRepository riderRepository,
            RiderLocationService riderLocationService) {
        this.riderRepository = riderRepository;
        this.riderLocationService = riderLocationService;
    }

    @Scheduled(fixedDelay = 15000)
    @Transactional
    public void markOfflineRiders() {

        Instant cutoff = Instant.now().minus(60, ChronoUnit.SECONDS);

        List<Rider> offlineRiders = new ArrayList<>();

        offlineRiders.addAll(
                riderRepository
                        .findByAvailableTrueAndLastLocationUpdateBefore(cutoff));

        offlineRiders.addAll(
                riderRepository
                        .findByAvailableTrueAndLastLocationUpdateIsNullAndCreatedAtBefore(cutoff));

        for (Rider rider : offlineRiders) {
            rider.setAvailable(false);
            riderLocationService.removeLocation(rider.getId());
        }
    }
}