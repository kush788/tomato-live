
package com.tomato.live.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.tomato.live.entity.DispatchOutbox;
import com.tomato.live.repository.DispatchOutboxRepository;

@ExtendWith(MockitoExtension.class)
class DispatchOutboxProcessorTest {

    @Mock
    private DispatchOutboxRepository outboxRepository;

    @Mock
    private DispatchService dispatchService;

    @InjectMocks
    private DispatchOutboxProcessor processor;

    private DispatchOutbox job;
    private UUID jobId;
    private UUID processingToken;

    @BeforeEach
    void setUp() {
        jobId = UUID.randomUUID();

        job = new DispatchOutbox(
                jobId,
                UUID.randomUUID(),
                "ORDER_READY",
                "{}"
        );

        job.markProcessing();
        processingToken = job.getProcessingToken();

        when(outboxRepository.findByIdForUpdate(jobId))
                .thenReturn(Optional.of(job));
    }

    @Test
    void completesJobWhenDispatchSucceeds() {
        when(dispatchService.dispatchOrder(job.getAggregateId()))
                .thenReturn(true);

        processor.process(jobId, processingToken);

        assertEquals("COMPLETED", job.getStatus());
        assertNotNull(job.getProcessedAt());
        assertNull(job.getProcessingToken());

        verify(dispatchService).dispatchOrder(job.getAggregateId());
    }

    @Test
    void schedulesRetryWhenDispatchReturnsFalse() {
        when(dispatchService.dispatchOrder(job.getAggregateId()))
                .thenReturn(false);

        processor.process(jobId, processingToken);

        assertEquals("PENDING", job.getStatus());
        assertNotNull(job.getNextAttemptAt());
        assertNull(job.getProcessingToken());

        verify(dispatchService).dispatchOrder(job.getAggregateId());
    }

    @Test
    void schedulesRetryWhenDispatchThrowsException() {
        when(dispatchService.dispatchOrder(job.getAggregateId()))
                .thenThrow(new RuntimeException("Temporary dispatch failure"));

        processor.process(jobId, processingToken);

        assertEquals("PENDING", job.getStatus());
        assertNotNull(job.getNextAttemptAt());
        assertNull(job.getProcessingToken());

        verify(dispatchService).dispatchOrder(job.getAggregateId());
    }

    @Test
    void ignoresJobWhenProcessingTokenDoesNotMatch() {
        UUID staleToken = UUID.randomUUID();

        processor.process(jobId, staleToken);

        assertEquals("PROCESSING", job.getStatus());

        verifyNoInteractions(dispatchService);
    }

    @Test
    void marksJobFailedAfterFifthAttemptThrowsException() {
        for (int i = 0; i < 4; i++) {
            job.scheduleRetry(Instant.now());
            job.markProcessing();
        }

        processingToken = job.getProcessingToken();

        when(dispatchService.dispatchOrder(job.getAggregateId()))
                .thenThrow(new RuntimeException("Repeated failure"));

        processor.process(jobId, processingToken);

        assertEquals("FAILED", job.getStatus());
        assertNotNull(job.getProcessedAt());
        assertNull(job.getProcessingToken());

        verify(dispatchService).dispatchOrder(job.getAggregateId());
    }

    @Test
    void throwsWhenOutboxJobDoesNotExist() {
        when(outboxRepository.findByIdForUpdate(jobId))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> processor.process(jobId, processingToken)
        );

        verifyNoInteractions(dispatchService);
    }
}
