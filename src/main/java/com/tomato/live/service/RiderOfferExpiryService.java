
package com.tomato.live.service;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tomato.live.entity.DispatchOutbox;
import com.tomato.live.entity.Order;
import com.tomato.live.entity.OrderStatus;
import com.tomato.live.entity.RiderOffer;
import com.tomato.live.entity.RiderOfferStatus;
import com.tomato.live.repository.DispatchOutboxRepository;
import com.tomato.live.repository.OrderRepository;
import com.tomato.live.repository.RiderOfferRepository;

@Service
public class RiderOfferExpiryService {

    private final RiderOfferRepository offerRepository;
    private final OrderRepository orderRepository;
    private final DispatchOutboxRepository outboxRepository;

    public RiderOfferExpiryService(
            RiderOfferRepository offerRepository,
            OrderRepository orderRepository,
            DispatchOutboxRepository outboxRepository) {

        this.offerRepository = offerRepository;
        this.orderRepository = orderRepository;
        this.outboxRepository = outboxRepository;
    }

    @Scheduled(fixedDelay = 1000)
    @Transactional
    public void expireOffers() {

        List<RiderOffer> expiredOffers =
                offerRepository.findByStatusAndExpiresAtBefore(
                        RiderOfferStatus.PENDING,
                        Instant.now());

        Set<UUID> affectedOrders = new HashSet<>();

        for (RiderOffer offer : expiredOffers) {
            offer.setStatus(RiderOfferStatus.EXPIRED);
            affectedOrders.add(offer.getOrderId());
        }

        for (UUID orderId : affectedOrders) {

            Order order = orderRepository.findById(orderId)
                    .orElse(null);

            if (order == null
                    || order.getStatus() != OrderStatus.READY
                    || order.getAssignedRiderId() != null) {
                continue;
            }

            DispatchOutbox event = new DispatchOutbox(
                    UUID.randomUUID(),
                    orderId,
                    "ORDER_READY",
                    "{\"orderId\":\"" + orderId + "\"}"
            );

            outboxRepository.save(event);
        }
    }
}
