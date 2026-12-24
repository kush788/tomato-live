
package com.tomato.live.repository;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tomato.live.entity.Rider;

public interface RiderRepository
        extends JpaRepository<Rider, UUID> {

    List<Rider> findByAvailableTrue();
    
    List<Rider> findByAvailableTrueAndLastLocationUpdateIsNullAndCreatedAtBefore(
            Instant cutoff);

    List<Rider> findByAvailableTrueAndCapacityGreaterThan(
            Integer capacity);
    
    List<Rider> findByAvailableTrueAndLastLocationUpdateBefore(
            Instant cutoff);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Rider r WHERE r.id = :id")
    Optional<Rider> findByIdForUpdate(@Param("id") UUID id);
}
