
package com.tomato.live.service;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Service
public class OrderTrackingService {

    private final ConcurrentHashMap<UUID, CopyOnWriteArrayList<SseEmitter>>
            emitters = new ConcurrentHashMap<>();

    public SseEmitter subscribe(UUID orderId) {

        SseEmitter emitter = new SseEmitter(0L);

        // Register emitter atomically for this order.
        emitters.compute(orderId, (id, orderEmitters) -> {
            if (orderEmitters == null) {
                orderEmitters = new CopyOnWriteArrayList<>();
            }

            orderEmitters.add(emitter);
            return orderEmitters;
        });

        // Clean up when the client disconnects or the connection ends.
        emitter.onCompletion(() -> removeEmitter(orderId, emitter));

        emitter.onTimeout(() -> removeEmitter(orderId, emitter));

        emitter.onError(error -> removeEmitter(orderId, emitter));

        // Send an initial event to establish the SSE connection.
        try {
            emitter.send(
                SseEmitter.event()
                    .name("connected")
                    .data("Tracking connection established for order " + orderId)
            );
        } catch (IOException exception) {
            removeEmitter(orderId, emitter);
            emitter.completeWithError(exception);
        }

        return emitter;
    }

    public void publish(UUID orderId, String eventName, Object data) {

        var orderEmitters = emitters.get(orderId);

        if (orderEmitters == null) {
            return;
        }

        for (SseEmitter emitter : orderEmitters) {

            try {
                emitter.send(
                    SseEmitter.event()
                        .name(eventName)
                        .data(data)
                );

            } catch (IOException | IllegalStateException exception) {

                removeEmitter(orderId, emitter);
                emitter.completeWithError(exception);
            }
        }
    }

    private void removeEmitter(UUID orderId, SseEmitter emitter) {

        emitters.computeIfPresent(orderId, (id, orderEmitters) -> {

            orderEmitters.remove(emitter);

            return orderEmitters.isEmpty() ? null : orderEmitters;
        });
    }
}
