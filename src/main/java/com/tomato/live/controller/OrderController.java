package com.tomato.live.controller;
import com.tomato.live.dto.EtaResponse;
import com.tomato.live.service.EtaService;
import java.util.UUID;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import com.tomato.live.dto.UpdateOrderStatusRequest;
import com.tomato.live.service.OrderTrackingService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import com.tomato.live.dto.CreateOrderRequest;
import com.tomato.live.dto.OrderResponse;
import com.tomato.live.service.OrderService;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final OrderTrackingService orderTrackingService;
    private final EtaService etaService;

    public OrderController(
            OrderService orderService,
            OrderTrackingService orderTrackingService,
            EtaService etaService) {

        this.orderService = orderService;
        this.orderTrackingService = orderTrackingService;
        this.etaService = etaService;
    }
    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(
            @Valid @RequestBody CreateOrderRequest request,
            @RequestHeader("Idempotency-Key") String idempotencyKey) {

        OrderResponse response = orderService.createOrder(
                request,
                idempotencyKey
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/{id}/status")
    public ResponseEntity<OrderResponse> updateOrderStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateOrderStatusRequest request) {

        OrderResponse response = orderService.updateOrderStatus(
                id,
                request.getStatus()
        );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrderById(
            @PathVariable UUID id) {

        return ResponseEntity.ok(orderService.getOrderById(id));
    }

    @GetMapping("/{id}/eta")
    public ResponseEntity<EtaResponse> getOrderEta(
            @PathVariable UUID id) {

        return ResponseEntity.ok(etaService.calculateEta(id));
    }

    @GetMapping(value = "/{id}/track", produces = "text/event-stream")
    public SseEmitter trackOrder(@PathVariable UUID id) {

        // Verify that the order exists before opening the stream.
        orderService.getOrderById(id);

        return orderTrackingService.subscribe(id);
    }
}
