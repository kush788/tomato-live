
package com.tomato.live.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tomato.live.entity.RiderOffer;
import com.tomato.live.entity.RiderOfferStatus;

public interface RiderOfferRepository
        extends JpaRepository<RiderOffer, UUID> {

    List<RiderOffer> findByRiderId(UUID riderId);

    List<RiderOffer> findByRiderIdAndStatus(
            UUID riderId, RiderOfferStatus status);

    Optional<RiderOffer> findByIdAndRiderId(
            UUID offerId, UUID riderId);

    List<RiderOffer> findByStatusAndExpiresAtBefore(
            RiderOfferStatus status, java.time.Instant time);

}
