
package com.tomato.live.service;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tomato.live.entity.DispatchOutbox;
import com.tomato.live.repository.DispatchOutboxRepository;

@Service
public class DispatchOutboxProcessor {

    private final DispatchOutboxRepository outboxRepository;
    private final DispatchService dispatchService;

    public DispatchOutboxProcessor(
            DispatchOutboxRepository outboxRepository,
            DispatchService dispatchService) {

        this.outboxRepository = outboxRepository;
        this.dispatchService = dispatchService;
    }

    @Transactional
    public void process(UUID jobId, UUID processingToken) {

        DispatchOutbox job =
                outboxRepository.findByIdForUpdate(jobId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Outbox job not found"));

        if (!"PROCESSING".equals(job.getStatus())
                || job.getProcessingToken() == null
                || !job.getProcessingToken().equals(processingToken)) {
            return;
        }

        try {
            boolean dispatched =
                    dispatchService.dispatchOrder(job.getAggregateId());

            if (dispatched) {
                job.markCompleted();
            } else {
                long retryDelaySeconds =
                        Math.min(300, 15L * job.getAttempts());

                job.scheduleRetry(
                        Instant.now().plusSeconds(retryDelaySeconds));
            }

        } catch (Exception exception) {

            if (job.getAttempts() >= 5) {
                job.markFailed();
            } else {
                long retryDelaySeconds =
                        Math.min(300, 15L * job.getAttempts());

                job.scheduleRetry(
                        Instant.now().plusSeconds(retryDelaySeconds));
            }
        }
    }
}
