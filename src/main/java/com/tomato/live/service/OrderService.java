package com.tomato.live.service;
import com.tomato.live.exception.IdempotencyConflictException;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tomato.live.dto.CreateOrderRequest;
import com.tomato.live.dto.OrderResponse;
import com.tomato.live.entity.Customer;
import com.tomato.live.entity.Order;
import com.tomato.live.entity.Payment;
import com.tomato.live.entity.Restaurant;
import com.tomato.live.repository.CustomerRepository;
import com.tomato.live.repository.OrderRepository;
import com.tomato.live.repository.RestaurantRepository;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final RestaurantRepository restaurantRepository;
    private final PaymentService paymentService;

    public OrderService(
            OrderRepository orderRepository,
            CustomerRepository customerRepository,
            RestaurantRepository restaurantRepository,
            PaymentService paymentService) {

        this.orderRepository = orderRepository;
        this.customerRepository = customerRepository;
        this.restaurantRepository = restaurantRepository;
        this.paymentService = paymentService;
    }

    @Transactional
    public OrderResponse createOrder(
            CreateOrderRequest request,
            String idempotencyKey) {

        // Serialize requests that use the same idempotency key.
        orderRepository.lockIdempotencyKey(idempotencyKey);

        // Check whether this request was already processed.
        var existingOrder = orderRepository
                .findByIdempotencyKey(idempotencyKey);

        if (existingOrder.isPresent()) {
            Order order = existingOrder.get();

            // Ensure the same key is not reused with different data.
            boolean sameRequest =
                    order.getCustomerId().equals(request.getCustomerId())
                    && order.getRestaurantId().equals(request.getRestaurantId())
                    && order.getTotal().compareTo(request.getTotal()) == 0;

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

        // Validate customer.
        Customer customer = customerRepository
                .findById(request.getCustomerId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Customer not found"));

        // Validate restaurant.
        Restaurant restaurant = restaurantRepository
                .findById(request.getRestaurantId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Restaurant not found"));

        if (!Boolean.TRUE.equals(restaurant.getActive())) {
            throw new IllegalArgumentException("Restaurant is inactive");
        }

        // Create order.
        Order order = new Order(
                UUID.randomUUID(),
                customer.getId(),
                restaurant.getId(),
                request.getTotal(),
                idempotencyKey
        );

        Order savedOrder = orderRepository.save(order);

        // Create pending payment in the same transaction.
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
}