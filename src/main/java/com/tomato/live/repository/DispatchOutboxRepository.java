
package com.tomato.live.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Lock;

import jakarta.persistence.LockModeType;

import com.tomato.live.entity.DispatchOutbox;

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

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT j FROM DispatchOutbox j WHERE j.id = :id")
    Optional<DispatchOutbox> findByIdForUpdate(
            @Param("id") UUID id);

    @Modifying
    @Query(value = """
            UPDATE dispatch_outbox
            SET status = 'PENDING',
                next_attempt_at = :now,
                processing_started_at = NULL,
                processing_token = NULL
            WHERE status = 'PROCESSING'
              AND processing_started_at < :cutoff
              AND attempts < 5
            """, nativeQuery = true)
    int recoverStaleProcessingJobs(
            @Param("cutoff") Instant cutoff,
            @Param("now") Instant now);

    @Modifying
    @Query(value = """
            UPDATE dispatch_outbox
            SET status = 'FAILED',
                processed_at = :now,
                processing_started_at = NULL,
                processing_token = NULL
            WHERE status = 'PROCESSING'
              AND processing_started_at < :cutoff
              AND attempts >= 5
            """, nativeQuery = true)
    int failExhaustedStaleJobs(
            @Param("cutoff") Instant cutoff,
            @Param("now") Instant now);
}
