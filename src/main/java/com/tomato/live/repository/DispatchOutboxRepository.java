
package com.tomato.live.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.tomato.live.entity.DispatchOutbox;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

public interface DispatchOutboxRepository
        extends JpaRepository<DispatchOutbox, UUID> {

    
    @Query(value = """
            SELECT *
            FROM dispatch_outbox
            WHERE status = 'PENDING'
              AND event_type = 'ORDER_READY'
              AND next_attempt_at <= :now
            ORDER BY created_at
            LIMIT :batchSize
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<DispatchOutbox> findPendingJobsForUpdate(
            @Param("now") Instant now,
            @Param("batchSize") int batchSize);
}
