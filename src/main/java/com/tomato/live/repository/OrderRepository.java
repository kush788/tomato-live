
package com.tomato.live.repository;
import com.tomato.live.entity.OrderStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import com.tomato.live.entity.Order;

public interface OrderRepository extends JpaRepository<Order, UUID> {

    @Query(value = "SELECT pg_advisory_xact_lock(hashtextextended(:key, 0))",
           nativeQuery = true)
    Object lockIdempotencyKey(@Param("key") String key);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :id")
    Optional<Order> findByIdForUpdate(@Param("id") UUID id);

    Optional<Order> findByIdempotencyKey(String idempotencyKey);

    List<Order> findByCustomerId(UUID customerId);

    List<Order> findByRestaurantId(UUID restaurantId);

    List<Order> findByAssignedRiderIdAndStatusIn(
            UUID riderId,
            List<OrderStatus> statuses);

    long countByAssignedRiderIdAndStatusIn(
            UUID riderId,
            List<OrderStatus> statuses);
}
