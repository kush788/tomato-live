
package com.tomato.live.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import com.tomato.live.entity.Rider;

public interface RiderRepository extends JpaRepository<Rider, UUID> {

    List<Rider> findByAvailableTrue();

    List<Rider> findByAvailableTrueAndLastLocationUpdateIsNullAndCreatedAtBefore(
            Instant cutoff);

    List<Rider> findByAvailableTrueAndCapacityGreaterThan(
            Integer capacity);

    List<Rider> findByAvailableTrueAndLastLocationUpdateBefore(
            Instant cutoff);

    @Modifying
    @Query("""
        UPDATE Rider r
        SET r.available = false
        WHERE r.available = true
          AND r.lastLocationUpdate IS NOT NULL
          AND r.lastLocationUpdate < :cutoff
    """)
    int markStaleRidersOffline(@Param("cutoff") Instant cutoff);

    @Modifying
    @Query("""
        UPDATE Rider r
        SET r.available = false
        WHERE r.available = true
          AND r.lastLocationUpdate IS NULL
          AND r.createdAt < :cutoff
    """)
    int markNeverPingedRidersOffline(@Param("cutoff") Instant cutoff);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Rider r WHERE r.id = :id")
    Optional<Rider> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            SELECT r.id FROM Rider r
            WHERE r.available = false
              AND r.lastLocationUpdate IS NOT NULL
              AND r.lastLocationUpdate < :cutoff
        """)
        List<UUID> findOfflineRiderIds(@Param("cutoff") Instant cutoff);
}
