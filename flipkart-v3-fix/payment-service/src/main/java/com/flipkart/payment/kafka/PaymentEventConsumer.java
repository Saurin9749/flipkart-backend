package com.flipkart.payment.kafka;

import com.flipkart.common.constant.KafkaTopics;
import com.flipkart.common.enums.PaymentStatus;
import com.flipkart.common.event.PaymentInitiatedEvent;
import com.flipkart.common.event.PaymentProcessedEvent;
import com.flipkart.payment.entity.Payment;
import com.flipkart.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * FIX H-1: Consumes PAYMENT_INITIATED events published by order-service after
 * inventory reservation succeeds. Creates a pending Payment record so the
 * client can call POST /payments/create to initiate the mock payment flow.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventConsumer {

    private final PaymentRepository paymentRepository;
    private final PaymentEventProducer paymentEventProducer;

    @KafkaListener(topics = KafkaTopics.PAYMENT_INITIATED, groupId = "payment-service-group")
    @Transactional
    public void handlePaymentInitiated(PaymentInitiatedEvent event) {
        log.info("Received PaymentInitiatedEvent for orderId={} amount={} currency={}",
                event.getOrderId(), event.getAmount(), event.getCurrency());

        // Idempotency: skip if a payment record already exists for this order
        if (paymentRepository.findByOrderId(event.getOrderId()).isPresent()) {
            log.warn("Payment record already exists for orderId={}, skipping duplicate event", event.getOrderId());
            return;
        }

        Payment payment = Payment.builder()
                .orderId(event.getOrderId())
                .userId(event.getUserId())
                .userEmail(event.getUserEmail())
                .amount(event.getAmount())
                .currency(event.getCurrency() != null ? event.getCurrency() : "INR")
                .gatewayName("RAZORPAY")
                .status(PaymentStatus.INITIATED)
                .build();

        paymentRepository.save(payment);
        log.info("Payment record created for orderId={} paymentId={}", event.getOrderId(), payment.getId());
        // The actual mock payment creation happens when the client calls
        // POST /api/v1/payments/create, passing this orderId.
        // verifyAndCapturePayment() will then publish PAYMENT_PROCESSED to close the Saga.
    }
}
