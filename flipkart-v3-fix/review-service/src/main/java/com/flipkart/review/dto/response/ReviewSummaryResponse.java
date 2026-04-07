package com.flipkart.review.dto.response;

import lombok.Builder;
import lombok.Data;
import java.util.Map;

@Data @Builder
public class ReviewSummaryResponse {
    private String productId;
    private Double averageRating;
    private Long totalReviews;
    private Map<Integer, Long> ratingDistribution;
}
