package com.tomato.live.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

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

        riderRepository.markStaleRidersOffline(cutoff);
        riderRepository.markNeverPingedRidersOffline(cutoff);

        List<UUID> offlineRiderIds =
                riderRepository.findOfflineRiderIds(cutoff);

        for (UUID riderId : offlineRiderIds) {
            riderLocationService.removeLocation(riderId);
        }
    }
}