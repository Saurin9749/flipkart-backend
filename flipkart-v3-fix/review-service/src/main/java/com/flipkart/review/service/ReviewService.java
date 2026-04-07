package com.flipkart.review.service;

import com.flipkart.common.dto.PagedResponse;
import com.flipkart.review.dto.request.CreateReviewRequest;
import com.flipkart.review.dto.response.ReviewResponse;
import com.flipkart.review.dto.response.ReviewSummaryResponse;
import org.springframework.data.domain.Pageable;

public interface ReviewService {
    ReviewResponse createReview(String userId, String userFullName, CreateReviewRequest request);
    ReviewResponse approveReview(String reviewId);
    ReviewResponse addSellerResponse(String reviewId, String sellerId, String response);
    ReviewResponse voteHelpful(String reviewId, String userId, boolean helpful);
    void deleteReview(String reviewId, String userId);
    PagedResponse<ReviewResponse> getProductReviews(String productId, Pageable pageable);
    PagedResponse<ReviewResponse> getMyReviews(String userId, Pageable pageable);
    PagedResponse<ReviewResponse> getPendingReviews(Pageable pageable);
    ReviewSummaryResponse getReviewSummary(String productId);
}
