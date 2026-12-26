
package com.tomato.live.service;

import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class DispatchWorker {

    private static final int BATCH_SIZE = 10;

    private final DispatchOutboxClaimService claimService;
    private final DispatchOutboxProcessor processor;

    public DispatchWorker(
            DispatchOutboxClaimService claimService,
            DispatchOutboxProcessor processor) {

        this.claimService = claimService;
        this.processor = processor;
    }

    @Scheduled(fixedDelay = 2000)
    public void processPendingJobs() {

        List<ClaimedDispatchJob> jobs =
                claimService.claimPendingJobs(BATCH_SIZE);

        for (ClaimedDispatchJob job : jobs) {
            processor.process(
                    job.jobId(),
                    job.processingToken()
            );
        }
    }
}
