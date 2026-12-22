package com.tomato.live.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tomato.live.entity.PaymentWebhookEvent;

public interface PaymentWebhookEventRepository
        extends JpaRepository<PaymentWebhookEvent, String> {
}