
package com.tomato.live.service;

import java.math.BigDecimal;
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
            BigDecimal amount) {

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

    @Transactional(readOnly = true)
    public boolean amountMatches(UUID orderId, BigDecimal webhookAmount) {

        Payment payment = getPaymentByOrderId(orderId);

        return payment.getAmount().compareTo(webhookAmount) == 0;
    }

    @Transactional
    public void updatePaymentStatus(
            UUID orderId,
            PaymentStatus status,
            String providerPaymentId) {

        Payment payment = paymentRepository
                .findByOrderIdForUpdate(orderId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Payment not found for order: " + orderId
                        ));

        PaymentStatus currentStatus = payment.getStatus();

        if (currentStatus == status) {
            return;
        }

        if (currentStatus != PaymentStatus.PENDING) {
            throw new IllegalStateException(
                    "Payment status cannot change from "
                    + currentStatus + " to " + status
            );
        }

        payment.setStatus(status);
        payment.setProviderPaymentId(providerPaymentId);
    }
}
