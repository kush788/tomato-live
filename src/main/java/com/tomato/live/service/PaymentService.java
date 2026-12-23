package com.tomato.live.service;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tomato.live.entity.Payment;
import com.tomato.live.entity.PaymentStatus;
import com.tomato.live.repository.PaymentRepository;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;

    public PaymentService(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Transactional
    public Payment createPendingPayment(
            UUID orderId,
            java.math.BigDecimal amount) {

        Payment payment = new Payment(
                UUID.randomUUID(),
                orderId,
                amount
        );

        return paymentRepository.save(payment);
    }

    @Transactional(readOnly = true)
    public Payment getPaymentByOrderId(UUID orderId) {
        return paymentRepository.findByOrderId(orderId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Payment not found for order: " + orderId
                        ));
    }

    @Transactional(readOnly = true)
    public boolean isPaymentSuccessful(UUID orderId) {

        Payment payment = getPaymentByOrderId(orderId);

        return payment.getStatus() == PaymentStatus.SUCCESS;
    }

    @Transactional
    public void updatePaymentStatus(
            UUID orderId,
            PaymentStatus status,
            String providerPaymentId) {

        Payment payment = getPaymentByOrderId(orderId);

        payment.setStatus(status);
        payment.setProviderPaymentId(providerPaymentId);

        paymentRepository.save(payment);
    }
}