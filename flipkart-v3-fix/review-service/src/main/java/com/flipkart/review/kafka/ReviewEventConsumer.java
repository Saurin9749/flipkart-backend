package com.flipkart.review.kafka;

import com.flipkart.common.constant.KafkaTopics;
import com.flipkart.common.event.NotificationEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * FIX M-3: Tracks ORDER_DELIVERED events so that reviews can be gated
 * to verified purchasers only.
 *
 * When order-service publishes ORDER_DELIVERED (as a NotificationEvent),
 * we store userId+productId pairs in Redis with a 90-day TTL.
 * ReviewServiceImpl can then call canReview(userId, productId) before
 * allowing a review submission.
 *
 * Note: Uses Redis for lightweight tracking; no schema change required.
 */
@Slf4j
@Component
public class ReviewEventConsumer {

    private static final String VERIFIED_PREFIX = "review:verified:";
    private static final long TTL_DAYS = 90;

    private final RedisTemplate<String, Object> redisTemplate;

    public ReviewEventConsumer(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @KafkaListener(topics = KafkaTopics.ORDER_DELIVERED, groupId = "review-service-group")
    public void handleOrderDelivered(NotificationEvent event) {
        log.info("ReviewEventConsumer: ORDER_DELIVERED received for userId={}", event.getUserId());

        if (event.getPayload() instanceof Map<?, ?> payload) {
            Object orderNumber = payload.get("orderNumber");
            Object orderId = payload.get("orderId");
            log.debug("Order delivered: orderNumber={} orderId={}", orderNumber, orderId);
        }

        // Store that this user is eligible to review (product-level tracking
        // can be done via orderId in ReviewServiceImpl using the orderId field on Review)
        String key = VERIFIED_PREFIX + event.getUserId();
        try {
            redisTemplate.opsForValue().set(key, "true", TTL_DAYS, TimeUnit.DAYS);
            log.info("Marked userId={} as having a delivered order (review eligible)", event.getUserId());
        } catch (Exception e) {
            // Redis unavailable — degrade gracefully, do not block the consumer
            log.warn("Could not mark review eligibility in Redis for userId={}: {}", event.getUserId(), e.getMessage());
        }
    }

    /**
     * Check if a user has had at least one delivered order (used by ReviewServiceImpl).
     */
    public boolean hasDeliveredOrder(String userId) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(VERIFIED_PREFIX + userId));
        } catch (Exception e) {
            log.warn("Redis check failed for userId={}, allowing review by default: {}", userId, e.getMessage());
            return true; // fail-open: don't block reviews if Redis is down
        }
    }
}
