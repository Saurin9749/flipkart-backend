package com.flipkart.cart.kafka;

import com.flipkart.common.constant.KafkaTopics;
import com.flipkart.common.event.PaymentProcessedEvent;
import com.flipkart.cart.service.CartService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * BUG FIX 5: Was listening to ORDER_CREATED — far too early in the SAGA.
 *
 * Problem: If inventory reservation fails or payment fails, the cart was already
 * permanently deleted, leaving the user with an empty cart and a cancelled order.
 *
 * Fix: Listen to PAYMENT_PROCESSED and only clear when status = "SUCCESS".
 * This guarantees the cart is only wiped when money has actually been collected
 * and the order will proceed to fulfillment.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CartEventConsumer {

    private final CartService cartService;

    @KafkaListener(topics = KafkaTopics.PAYMENT_PROCESSED, groupId = "cart-service-group")
    public void handlePaymentProcessed(PaymentProcessedEvent event) {
        // Only clear on confirmed payment — never on failure or pending
        if (!"SUCCESS".equals(event.getStatus())) {
            log.debug("CartEventConsumer: payment status={} for orderId={}, keeping cart for userId={}",
                    event.getStatus(), event.getOrderId(), event.getUserId());
            return;
        }

        log.info("CartEventConsumer: clearing cart for userId={} after successful payment for orderId={}",
                event.getUserId(), event.getOrderId());
        try {
            cartService.clearCart(event.getUserId());
            log.info("Cart cleared successfully for userId={}", event.getUserId());
        } catch (Exception e) {
            // Non-critical — order is confirmed and paid; log and continue
            log.error("Failed to clear cart for userId={}: {}", event.getUserId(), e.getMessage());
        }
    }
}
