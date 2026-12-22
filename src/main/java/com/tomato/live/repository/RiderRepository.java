
package com.tomato.live.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tomato.live.entity.Rider;

public interface RiderRepository
        extends JpaRepository<Rider, UUID> {

    List<Rider> findByAvailableTrue();

    List<Rider> findByAvailableTrueAndCapacityGreaterThan(
            Integer capacity);

}
