
package com.tomato.live.repository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tomato.live.entity.RiderOffer;
import com.tomato.live.entity.RiderOfferStatus;

public interface RiderOfferRepository
        extends JpaRepository<RiderOffer, UUID> {

	boolean existsByOrderIdAndRiderId(UUID orderId, UUID riderId);
	
	Optional<RiderOffer> findByOrderIdAndRiderId(
	        UUID orderId,
	        UUID riderId);
	
	boolean existsByOrderIdAndStatus(
	        UUID orderId,
	        RiderOfferStatus status);
    List<RiderOffer> findByRiderId(UUID riderId);

    List<RiderOffer> findByRiderIdAndStatus(
            UUID riderId, RiderOfferStatus status);

    Optional<RiderOffer> findByIdAndRiderId(
            UUID offerId, UUID riderId);

    List<RiderOffer> findByStatusAndExpiresAtBefore(
            RiderOfferStatus status, java.time.Instant time);

    
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
           SELECT o FROM RiderOffer o
           WHERE o.id = :offerId
           AND o.riderId = :riderId
           """)
    Optional<RiderOffer> findByIdAndRiderIdForUpdate(
            @Param("offerId") UUID offerId,
            @Param("riderId") UUID riderId);
    
    @Modifying
    @Query("""
           UPDATE RiderOffer o
           SET o.status = :status
           WHERE o.orderId = :orderId
           AND o.status = :pendingStatus
           AND o.id <> :acceptedOfferId
           """)
    int cancelOtherPendingOffers(
            @Param("orderId") UUID orderId,
            @Param("acceptedOfferId") UUID acceptedOfferId,
            @Param("status") RiderOfferStatus status,
            @Param("pendingStatus") RiderOfferStatus pendingStatus);
}
