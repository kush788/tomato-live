
package com.tomato.live.service;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.tomato.live.entity.Customer;
import com.tomato.live.entity.Restaurant;
import com.tomato.live.entity.Order;
import com.tomato.live.entity.OrderStatus;
import com.tomato.live.entity.DispatchOutbox;

import com.tomato.live.repository.CustomerRepository;
import com.tomato.live.repository.RestaurantRepository;
import com.tomato.live.repository.OrderRepository;
import com.tomato.live.repository.DispatchOutboxRepository;

@SpringBootTest
@Transactional
class DispatchOutboxCrashRecoveryTest {

    @Autowired
    private DispatchOutboxRepository outboxRepository;

    @Autowired
    private DispatchOutboxClaimService claimService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private RestaurantRepository restaurantRepository;

    @Autowired
    private OrderRepository orderRepository;

    @PersistenceContext
    private EntityManager entityManager;

    private UUID createOrder() {

        UUID customerId = UUID.randomUUID();
        UUID restaurantId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        Customer customer = new Customer(
                customerId,
                "Crash Recovery Customer",
                "9" + System.currentTimeMillis()
        );
        customerRepository.saveAndFlush(customer);

        Restaurant restaurant = new Restaurant(
                restaurantId,
                "Crash Recovery Restaurant",
                28.6139,
                77.2090
        );
        restaurantRepository.saveAndFlush(restaurant);

        Order order = new Order(
                orderId,
                customerId,
                restaurantId,
                new BigDecimal("199.50"),
                "crash-recovery-" + orderId
        );
        order.setStatus(OrderStatus.READY);
        orderRepository.saveAndFlush(order);

        return orderId;
    }

    @Test
    void recoversStaleJobAndClaimsItAgain() {

        UUID jobId = UUID.randomUUID();
        UUID orderId = createOrder();

        DispatchOutbox job = new DispatchOutbox(
                jobId,
                orderId,
                "ORDER_READY",
                "{}"
        );

        job.markProcessing();
        outboxRepository.saveAndFlush(job);

        jdbcTemplate.update(
                """
                UPDATE dispatch_outbox
                SET attempts = 2,
                    processing_started_at = ?,
                    processing_token = ?
                WHERE id = ?
                """,
                Timestamp.from(Instant.now().minusSeconds(600)),
                UUID.randomUUID(),
                jobId
        );

        // Clear Hibernate's cached entity before recovery.
        entityManager.clear();

        var claimedJobs = claimService.claimPendingJobs(100);

        assertTrue(
                claimedJobs.stream()
                        .anyMatch(claimed -> claimed.jobId().equals(jobId)),
                "Recovered job should be claimed again"
        );

        String status = jdbcTemplate.queryForObject(
                "SELECT status FROM dispatch_outbox WHERE id = ?",
                String.class,
                jobId
        );

        Integer attempts = jdbcTemplate.queryForObject(
                "SELECT attempts FROM dispatch_outbox WHERE id = ?",
                Integer.class,
                jobId
        );

        UUID processingToken = jdbcTemplate.queryForObject(
                "SELECT processing_token FROM dispatch_outbox WHERE id = ?",
                UUID.class,
                jobId
        );

        assertEquals("PROCESSING", status);
        assertEquals(3, attempts);
        assertNotNull(processingToken);
    }

    @Test
    void marksStaleJobFailedAfterFiveAttempts() {

        UUID jobId = UUID.randomUUID();
        UUID orderId = createOrder();

        DispatchOutbox job = new DispatchOutbox(
                jobId,
                orderId,
                "ORDER_READY",
                "{}"
        );

        job.markProcessing();
        outboxRepository.saveAndFlush(job);

        jdbcTemplate.update(
                """
                UPDATE dispatch_outbox
                SET attempts = 5,
                    processing_started_at = ?,
                    processing_token = ?
                WHERE id = ?
                """,
                Timestamp.from(Instant.now().minusSeconds(600)),
                UUID.randomUUID(),
                jobId
        );

        // Clear Hibernate's cached entity before recovery.
        entityManager.clear();

        claimService.claimPendingJobs(100);

        String status = jdbcTemplate.queryForObject(
                "SELECT status FROM dispatch_outbox WHERE id = ?",
                String.class,
                jobId
        );

        Integer attempts = jdbcTemplate.queryForObject(
                "SELECT attempts FROM dispatch_outbox WHERE id = ?",
                Integer.class,
                jobId
        );

        Timestamp processedAt = jdbcTemplate.queryForObject(
                "SELECT processed_at FROM dispatch_outbox WHERE id = ?",
                Timestamp.class,
                jobId
        );

        UUID processingToken = jdbcTemplate.queryForObject(
                "SELECT processing_token FROM dispatch_outbox WHERE id = ?",
                UUID.class,
                jobId
        );

        assertEquals("FAILED", status);
        assertEquals(5, attempts);
        assertNotNull(processedAt);
        assertNull(processingToken);
    }
}
