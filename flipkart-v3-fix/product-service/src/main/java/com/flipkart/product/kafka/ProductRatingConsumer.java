package com.flipkart.product.kafka;

import com.flipkart.common.constant.KafkaTopics;
import com.flipkart.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * FIX D: Consumes REVIEW_APPROVED events published by review-service
 * and updates the product's average rating and total ratings count.
 * Without this, product ratings NEVER update after review approval.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProductRatingConsumer {

    private final ProductRepository productRepository;

    @KafkaListener(topics = KafkaTopics.REVIEW_APPROVED, groupId = "product-service-group")
    @Transactional
    public void handleReviewApproved(Map<String, Object> event) {
        try {
            String productId = (String) event.get("productId");
            Double averageRating = event.get("averageRating") instanceof Number
                    ? ((Number) event.get("averageRating")).doubleValue() : null;
            Long totalRatings = event.get("totalRatings") instanceof Number
                    ? ((Number) event.get("totalRatings")).longValue() : null;

            if (productId == null) {
                log.warn("ProductRatingConsumer: received REVIEW_APPROVED event with null productId");
                return;
            }

            productRepository.findById(productId).ifPresent(product -> {
                if (averageRating != null) {
                    product.setAverageRating(averageRating);
                }
                if (totalRatings != null) {
                    product.setTotalRatings(totalRatings.intValue());
                }
                productRepository.save(product);
                log.info("Updated product {} rating to {} ({} reviews)",
                        productId, averageRating, totalRatings);
            });

        } catch (Exception e) {
            log.error("Failed to process REVIEW_APPROVED event: {}", e.getMessage(), e);
        }
    }
}
