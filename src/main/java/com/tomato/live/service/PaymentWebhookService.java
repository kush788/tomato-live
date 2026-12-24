
package com.tomato.live.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tomato.live.dto.PaymentWebhookRequest;
import com.tomato.live.entity.PaymentStatus;

@Service
public class PaymentWebhookService {

    private final PaymentService paymentService;
    private final PaymentWebhookEventService eventService;

    public PaymentWebhookService(
            PaymentService paymentService,
            PaymentWebhookEventService eventService) {
        this.paymentService = paymentService;
        this.eventService = eventService;
    }

    @Transactional
    public boolean process(PaymentWebhookRequest request) {

        if (!"payment.succeeded".equals(request.getType())) {
            throw new IllegalArgumentException(
                    "Unsupported payment event type");
        }

        var data = request.getData();

        boolean amountMatches = paymentService.amountMatches(
                data.getOrder_id(),
                data.getAmount()
        );

        if (!amountMatches) {
            throw new IllegalArgumentException(
                    "Webhook amount does not match order payment");
        }

        // Record the event atomically to prevent replay.
        boolean isNewEvent = eventService.recordEvent(request.getId());

        if (!isNewEvent) {
            return false;
        }

        // Payment update and dispatch outbox insert join this transaction.
        paymentService.updatePaymentStatus(
                data.getOrder_id(),
                PaymentStatus.SUCCESS,
                null
        );

        return true;
    }
}
