package com.flipkart.review.dto.response;

import com.flipkart.review.entity.ReviewStatus;
import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data @Builder
public class ReviewResponse {
    private String id;
    private String productId;
    private String userId;
    private String userFullName;
    private String orderId;
    private Integer rating;
    private String title;
    private String content;
    private List<String> imageUrls;
    private ReviewStatus status;
    private Integer helpfulVotes;
    private Integer totalVotes;
    private Boolean verifiedPurchase;
    private String sellerResponse;
    private LocalDateTime sellerRespondedAt;
    private LocalDateTime createdAt;
}
