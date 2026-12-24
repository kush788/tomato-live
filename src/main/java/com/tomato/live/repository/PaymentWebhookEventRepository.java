
package com.tomato.live.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.tomato.live.entity.PaymentWebhookEvent;

public interface PaymentWebhookEventRepository
        extends JpaRepository<PaymentWebhookEvent, String> {

    @Modifying
    @Query(value = """
            INSERT INTO payment_webhook_events (event_id)
            VALUES (:eventId)
            ON CONFLICT (event_id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("eventId") String eventId);
}
