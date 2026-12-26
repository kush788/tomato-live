
package com.tomato.live.service;

import java.time.Instant;
import java.util.List;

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
    public List<ClaimedDispatchJob> claimPendingJobs(int batchSize) {

        Instant now = Instant.now();
        Instant cutoff = now.minusSeconds(300);

        outboxRepository.recoverStaleProcessingJobs(cutoff, now);
        outboxRepository.failExhaustedStaleJobs(cutoff, now);

        List<DispatchOutbox> jobs =
                outboxRepository.findPendingJobsForUpdate(
                        now,
                        batchSize
                );

        for (DispatchOutbox job : jobs) {
            job.markProcessing();
        }

        outboxRepository.saveAll(jobs);
        outboxRepository.flush();

        return jobs.stream()
                .map(job -> new ClaimedDispatchJob(
                        job.getId(),
                        job.getProcessingToken()
                ))
                .toList();
    }
}
