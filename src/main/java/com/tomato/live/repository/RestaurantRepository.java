
package com.tomato.live.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tomato.live.entity.Restaurant;

public interface RestaurantRepository
        extends JpaRepository<Restaurant, UUID> {

    List<Restaurant> findByActiveTrue();

}
