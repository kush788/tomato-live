
package com.tomato.live.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tomato.live.entity.DispatchOutbox;
import com.tomato.live.repository.DispatchOutboxRepository;

@Service
public class DispatchOutboxClaimService {

    private final DispatchOutboxRepository outboxRepository;

    public DispatchOutboxClaimService(
            DispatchOutboxRepository outboxRepository) {
        this.outboxRepository = outboxRepository;
    }

    @Transactional
    public List<UUID> claimPendingJobs(int batchSize) {

        List<DispatchOutbox> jobs =
                outboxRepository.findPendingJobsForUpdate(
                        Instant.now(),
                        batchSize
                );

        for (DispatchOutbox job : jobs) {
            job.markProcessing();
        }

        outboxRepository.saveAll(jobs);

        return jobs.stream()
                .map(DispatchOutbox::getId)
                .toList();
    }
}
