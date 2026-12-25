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

        emitters.computeIfAbsent(
                orderId,
                id -> new CopyOnWriteArrayList<>()
        ).add(emitter);

        emitter.onCompletion(() -> removeEmitter(orderId, emitter));
        emitter.onTimeout(() -> removeEmitter(orderId, emitter));
        emitter.onError(error -> removeEmitter(orderId, emitter));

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
            } catch (IOException exception) {
                removeEmitter(orderId, emitter);
            }
        }
    }

    private void removeEmitter(UUID orderId, SseEmitter emitter) {

        var orderEmitters = emitters.get(orderId);

        if (orderEmitters != null) {
            orderEmitters.remove(emitter);

            if (orderEmitters.isEmpty()) {
                emitters.remove(orderId, orderEmitters);
            }
        }
    }
}
