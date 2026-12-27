
package com.tomato.live;

import com.tomato.live.entity.Customer;
import com.tomato.live.entity.Order;
import com.tomato.live.entity.OrderStatus;
import com.tomato.live.entity.Payment;
import com.tomato.live.entity.PaymentStatus;
import com.tomato.live.entity.Restaurant;
import com.tomato.live.entity.Rider;
import com.tomato.live.entity.RiderOffer;
import com.tomato.live.entity.RiderOfferStatus;
import com.tomato.live.repository.CustomerRepository;
import com.tomato.live.repository.OrderRepository;
import com.tomato.live.repository.PaymentRepository;
import com.tomato.live.repository.RestaurantRepository;
import com.tomato.live.repository.RiderOfferRepository;
import com.tomato.live.repository.RiderRepository;
import com.tomato.live.service.RiderOfferAcceptanceService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class RiderOfferConcurrencyTest {

    @Autowired
    private RiderOfferAcceptanceService acceptanceService;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private RestaurantRepository restaurantRepository;

    @Autowired
    private RiderRepository riderRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private RiderOfferRepository offerRepository;

    @Test
    void onlyOneRiderCanAcceptTheSameOrder() throws Exception {

        UUID customerId = UUID.randomUUID();
        UUID restaurantId = UUID.randomUUID();
        UUID riderOneId = UUID.randomUUID();
        UUID riderTwoId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        UUID offerOneId = UUID.randomUUID();
        UUID offerTwoId = UUID.randomUUID();

        Customer customer = new Customer(
                customerId, "Concurrency Customer",
                "9" + System.currentTimeMillis()
        );
        customerRepository.saveAndFlush(customer);

        Restaurant restaurant = new Restaurant(
                restaurantId, "Concurrency Restaurant",
                28.6139, 77.2090
        );
        restaurantRepository.saveAndFlush(restaurant);

        Instant now = Instant.now();

        Rider riderOne = new Rider(
                riderOneId, "Rider One",
                "8" + System.currentTimeMillis(), 2
        );
        riderOne.setAvailable(true);
        riderOne.setLastLocationUpdate(now);
        riderRepository.saveAndFlush(riderOne);

        Rider riderTwo = new Rider(
                riderTwoId, "Rider Two",
                "7" + System.currentTimeMillis(), 2
        );
        riderTwo.setAvailable(true);
        riderTwo.setLastLocationUpdate(now);
        riderRepository.saveAndFlush(riderTwo);

        Order order = new Order(
                orderId, customerId, restaurantId,
                new BigDecimal("199.50"),
                "concurrency-" + orderId
        );
        order.setStatus(OrderStatus.READY);
        orderRepository.saveAndFlush(order);

        Payment payment = new Payment(
                UUID.randomUUID(), orderId,
                new BigDecimal("199.50")
        );
        payment.setStatus(PaymentStatus.SUCCESS);
        paymentRepository.saveAndFlush(payment);

        RiderOffer offerOne = new RiderOffer(
                offerOneId, orderId, riderOneId,
                Instant.now().plusSeconds(300)
        );

        RiderOffer offerTwo = new RiderOffer(
                offerTwoId, orderId, riderTwoId,
                Instant.now().plusSeconds(300)
        );

        offerRepository.saveAndFlush(offerOne);
        offerRepository.saveAndFlush(offerTwo);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<Boolean> first = executor.submit(() -> {
                ready.countDown();
                start.await();

                try {
                    acceptanceService.acceptOffer(riderOneId, offerOneId);
                    return true;
                } catch (IllegalStateException expected) {
                    return false;
                }
            });

            Future<Boolean> second = executor.submit(() -> {
                ready.countDown();
                start.await();

                try {
                    acceptanceService.acceptOffer(riderTwoId, offerTwoId);
                    return true;
                } catch (IllegalStateException expected) {
                    return false;
                }
            });

            assertTrue(ready.await(5, TimeUnit.SECONDS));

            start.countDown();

            boolean firstAccepted = first.get(15, TimeUnit.SECONDS);
            boolean secondAccepted = second.get(15, TimeUnit.SECONDS);

            assertNotEquals(
                    firstAccepted,
                    secondAccepted,
                    "Exactly one rider must accept the order"
            );

        } finally {
            executor.shutdownNow();
        }

        Order savedOrder = orderRepository.findById(orderId).orElseThrow();

        RiderOffer savedOfferOne =
                offerRepository.findById(offerOneId).orElseThrow();

        RiderOffer savedOfferTwo =
                offerRepository.findById(offerTwoId).orElseThrow();

        assertNotNull(savedOrder.getAssignedRiderId());

        assertTrue(
                savedOrder.getAssignedRiderId().equals(riderOneId)
                || savedOrder.getAssignedRiderId().equals(riderTwoId)
        );

        assertEquals(
                1,
                (savedOfferOne.getStatus() == RiderOfferStatus.ACCEPTED ? 1 : 0)
                + (savedOfferTwo.getStatus() == RiderOfferStatus.ACCEPTED ? 1 : 0)
        );

        assertTrue(
                savedOfferOne.getStatus() == RiderOfferStatus.CANCELLED
                || savedOfferTwo.getStatus() == RiderOfferStatus.CANCELLED
        );
    }

@Test
void riderCannotExceedCapacityDuringConcurrentAcceptances() throws Exception {

    UUID customerId = UUID.randomUUID();
    UUID restaurantId = UUID.randomUUID();
    UUID riderId = UUID.randomUUID();

    UUID orderOneId = UUID.randomUUID();
    UUID orderTwoId = UUID.randomUUID();

    UUID offerOneId = UUID.randomUUID();
    UUID offerTwoId = UUID.randomUUID();

    customerRepository.saveAndFlush(
            new Customer(customerId, "Capacity Customer",
                    "9" + System.currentTimeMillis())
    );

    restaurantRepository.saveAndFlush(
            new Restaurant(restaurantId, "Capacity Restaurant",
                    28.6139, 77.2090)
    );

    Rider rider = new Rider(
            riderId, "Limited Capacity Rider",
            "8" + System.currentTimeMillis(), 1
    );
    rider.setAvailable(true);
    rider.setLastLocationUpdate(Instant.now());
    riderRepository.saveAndFlush(rider);

    Order orderOne = new Order(
            orderOneId, customerId, restaurantId,
            new BigDecimal("100.00"), "capacity-" + orderOneId
    );
    orderOne.setStatus(OrderStatus.READY);
    orderRepository.saveAndFlush(orderOne);

    Order orderTwo = new Order(
            orderTwoId, customerId, restaurantId,
            new BigDecimal("150.00"), "capacity-" + orderTwoId
    );
    orderTwo.setStatus(OrderStatus.READY);
    orderRepository.saveAndFlush(orderTwo);

    Payment paymentOne = new Payment(
            UUID.randomUUID(), orderOneId, new BigDecimal("100.00")
    );
    paymentOne.setStatus(PaymentStatus.SUCCESS);
    paymentRepository.saveAndFlush(paymentOne);

    Payment paymentTwo = new Payment(
            UUID.randomUUID(), orderTwoId, new BigDecimal("150.00")
    );
    paymentTwo.setStatus(PaymentStatus.SUCCESS);
    paymentRepository.saveAndFlush(paymentTwo);

    offerRepository.saveAndFlush(
            new RiderOffer(offerOneId, orderOneId, riderId,
                    Instant.now().plusSeconds(300))
    );

    offerRepository.saveAndFlush(
            new RiderOffer(offerTwoId, orderTwoId, riderId,
                    Instant.now().plusSeconds(300))
    );

    CountDownLatch ready = new CountDownLatch(2);
    CountDownLatch start = new CountDownLatch(1);

    ExecutorService executor = Executors.newFixedThreadPool(2);

    try {
        Future<Boolean> first = executor.submit(() -> {
            ready.countDown();
            start.await();

            try {
                acceptanceService.acceptOffer(riderId, offerOneId);
                return true;
            } catch (IllegalStateException expected) {
                return false;
            }
        });

        Future<Boolean> second = executor.submit(() -> {
            ready.countDown();
            start.await();

            try {
                acceptanceService.acceptOffer(riderId, offerTwoId);
                return true;
            } catch (IllegalStateException expected) {
                return false;
            }
        });

        assertTrue(ready.await(5, TimeUnit.SECONDS));
        start.countDown();

        boolean firstAccepted = first.get(15, TimeUnit.SECONDS);
        boolean secondAccepted = second.get(15, TimeUnit.SECONDS);

        assertNotEquals(
                firstAccepted,
                secondAccepted,
                "A rider with capacity 1 must accept exactly one order"
        );

    } finally {
        executor.shutdownNow();
    }

    long assignedOrders =
            orderRepository.countByAssignedRiderIdAndStatusIn(
                    riderId,
                    java.util.List.of(
                            OrderStatus.ACCEPTED,
                            OrderStatus.READY,
                            OrderStatus.PICKED_UP
                    )
            );

    assertEquals(1, assignedOrders,
            "Rider must never exceed capacity");
}

}
