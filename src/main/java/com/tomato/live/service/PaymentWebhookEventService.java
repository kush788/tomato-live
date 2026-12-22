package com.tomato.live.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tomato.live.entity.PaymentWebhookEvent;
import com.tomato.live.repository.PaymentWebhookEventRepository;

@Service
public class PaymentWebhookEventService {

    private final PaymentWebhookEventRepository eventRepository;

    public PaymentWebhookEventService(
            PaymentWebhookEventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @Transactional
    public boolean recordEvent(String eventId) {

        if (eventRepository.existsById(eventId)) {
            return false;
        }

        eventRepository.save(new PaymentWebhookEvent(eventId));
        return true;
    }
}