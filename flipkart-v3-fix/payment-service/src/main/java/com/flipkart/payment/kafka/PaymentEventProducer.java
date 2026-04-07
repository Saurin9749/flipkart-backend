package com.flipkart.payment.kafka;

import com.flipkart.common.constant.KafkaTopics;
import com.flipkart.common.event.PaymentProcessedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void sendPaymentProcessedEvent(PaymentProcessedEvent event) {
        kafkaTemplate.send(
                KafkaTopics.PAYMENT_PROCESSED,
                event.getOrderId(),
                event
        );
        log.info("Published PaymentProcessedEvent for orderId={} status={}", event.getOrderId(), event.getStatus());
    }

    public void sendPaymentFailedEvent(PaymentProcessedEvent event) {
        kafkaTemplate.send(
                KafkaTopics.PAYMENT_FAILED,
                event.getOrderId(),
                event
        );
        log.info("Published PaymentFailedEvent for orderId={}", event.getOrderId());
    }
}