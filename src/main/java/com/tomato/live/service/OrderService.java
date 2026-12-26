
package com.tomato.live.service;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.tomato.live.dto.CreateOrderRequest;
import com.tomato.live.dto.OrderResponse;
import com.tomato.live.entity.Customer;
import com.tomato.live.entity.DispatchOutbox;
import com.tomato.live.entity.Order;
import com.tomato.live.entity.OrderStatus;
import com.tomato.live.entity.Restaurant;
import com.tomato.live.exception.IdempotencyConflictException;
import com.tomato.live.exception.OrderStatusConflictException;
import com.tomato.live.repository.CustomerRepository;
import com.tomato.live.repository.DispatchOutboxRepository;
import com.tomato.live.repository.OrderRepository;
import com.tomato.live.repository.RestaurantRepository;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final RestaurantRepository restaurantRepository;
    private final PaymentService paymentService;
    private final DispatchOutboxRepository outboxRepository;
    private final OrderTrackingService orderTrackingService;

    public OrderService(
            OrderRepository orderRepository,
            CustomerRepository customerRepository,
            RestaurantRepository restaurantRepository,
            PaymentService paymentService,
            DispatchOutboxRepository outboxRepository,
            OrderTrackingService orderTrackingService) {

        this.orderRepository = orderRepository;
        this.customerRepository = customerRepository;
        this.restaurantRepository = restaurantRepository;
        this.paymentService = paymentService;
        this.outboxRepository = outboxRepository;
        this.orderTrackingService = orderTrackingService;
    }

    @Transactional
    public OrderResponse createOrder(
            CreateOrderRequest request,
            String idempotencyKey) {

    if ((request.getDeliveryLatitude() == null)
            != (request.getDeliveryLongitude() == null)) {
        throw new IllegalArgumentException(
                "Both delivery latitude and longitude must be provided together");
    }

        orderRepository.lockIdempotencyKey(idempotencyKey);

        var existingOrder = orderRepository
                .findByIdempotencyKey(idempotencyKey);

        if (existingOrder.isPresent()) {
            Order order = existingOrder.get();

            boolean sameRequest =
                    order.getCustomerId().equals(request.getCustomerId())
                    && order.getRestaurantId().equals(request.getRestaurantId())
                    && order.getTotal().compareTo(request.getTotal()) == 0
                    && java.util.Objects.equals(
                            order.getDeliveryLatitude(),
                            request.getDeliveryLatitude())
                    && java.util.Objects.equals(
                            order.getDeliveryLongitude(),
                            request.getDeliveryLongitude());

            if (!sameRequest) {
                throw new IdempotencyConflictException(
                        "Idempotency key already used with different request data");
            }

            return new OrderResponse(
                    order.getId(),
                    order.getStatus(),
                    order.getTotal(),
                    order.getCreatedAt()
            );
        }

        Customer customer = customerRepository
                .findById(request.getCustomerId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Customer not found"));

        Restaurant restaurant = restaurantRepository
                .findById(request.getRestaurantId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Restaurant not found"));

        if (!Boolean.TRUE.equals(restaurant.getActive())) {
            throw new IllegalArgumentException("Restaurant is inactive");
        }

        Order order = new Order(
                UUID.randomUUID(),
                customer.getId(),
                restaurant.getId(),
                request.getTotal(),
                idempotencyKey
        );
        order.setDeliveryLatitude(request.getDeliveryLatitude());
        order.setDeliveryLongitude(request.getDeliveryLongitude());


        Order savedOrder = orderRepository.save(order);

        paymentService.createPendingPayment(
                savedOrder.getId(),
                savedOrder.getTotal()
        );

        return new OrderResponse(
                savedOrder.getId(),
                savedOrder.getStatus(),
                savedOrder.getTotal(),
                savedOrder.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(UUID orderId) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Order not found"));

        return new OrderResponse(
                order.getId(),
                order.getStatus(),
                order.getTotal(),
                order.getCreatedAt()
        );
    }

    @Transactional
    public OrderResponse updateOrderStatus(
            UUID orderId,
            OrderStatus newStatus) {

        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Order not found"));

        OrderStatus currentStatus = order.getStatus();

        boolean validTransition = switch (currentStatus) {
            case PLACED ->
                    newStatus == OrderStatus.ACCEPTED
                    || newStatus == OrderStatus.CANCELLED;

            case ACCEPTED ->
                    newStatus == OrderStatus.READY
                    || newStatus == OrderStatus.CANCELLED;

            case READY ->
                    newStatus == OrderStatus.PICKED_UP
                    || newStatus == OrderStatus.CANCELLED;

            case PICKED_UP ->
                    newStatus == OrderStatus.DELIVERED;

            case DELIVERED, CANCELLED -> false;
        };

        if (!validTransition) {
            throw new OrderStatusConflictException(
                    "Invalid order status transition: "
                    + currentStatus + " -> " + newStatus
            );
        }

        if (newStatus == OrderStatus.ACCEPTED
                && !paymentService.isPaymentSuccessful(orderId)) {

            throw new IllegalStateException(
                    "Order cannot be accepted before payment succeeds"
            );
        }

        order.setStatus(newStatus);

        if (newStatus == OrderStatus.READY) {

            String payload =
                    "{\"orderId\":\"" + orderId + "\"}";

            DispatchOutbox event = new DispatchOutbox(
                    UUID.randomUUID(),
                    orderId,
                    "ORDER_READY",
                    payload
            );

            outboxRepository.save(event);
        }

        Order updatedOrder = orderRepository.save(order);

        OrderResponse response = new OrderResponse(
                updatedOrder.getId(),
                updatedOrder.getStatus(),
                updatedOrder.getTotal(),
                updatedOrder.getCreatedAt()
        );

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        orderTrackingService.publish(
                                orderId,
                                "order-status",
                                response
                        );
                    }
                }
        );

        return response;
    }
}
