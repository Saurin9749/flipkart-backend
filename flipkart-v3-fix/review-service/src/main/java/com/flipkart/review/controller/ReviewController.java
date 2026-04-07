package com.flipkart.review.controller;

import com.flipkart.common.dto.ApiResponse;
import com.flipkart.common.dto.PagedResponse;
import com.flipkart.review.dto.request.CreateReviewRequest;
import com.flipkart.review.dto.response.ReviewResponse;
import com.flipkart.review.dto.response.ReviewSummaryResponse;
import com.flipkart.review.service.ReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/reviews")
@RequiredArgsConstructor
@Tag(name = "Reviews", description = "Product reviews and ratings")
public class ReviewController {

    private final ReviewService reviewService;

    @PostMapping
    @Operation(summary = "Create a product review (verified purchase required)")
    public ResponseEntity<ApiResponse<ReviewResponse>> createReview(
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader(value = "X-User-Name", defaultValue = "User") String userName,
            @Valid @RequestBody CreateReviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Review submitted for moderation",
                        reviewService.createReview(userId, userName, request)));
    }

    @GetMapping("/product/{productId}")
    @Operation(summary = "Get approved reviews for a product")
    public ResponseEntity<ApiResponse<PagedResponse<ReviewResponse>>> getProductReviews(
            @PathVariable String productId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "helpfulVotes") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        Sort sort = sortDir.equalsIgnoreCase("desc") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        return ResponseEntity.ok(ApiResponse.success(
                reviewService.getProductReviews(productId, PageRequest.of(page, size, sort))));
    }

    @GetMapping("/product/{productId}/summary")
    @Operation(summary = "Get review summary and rating distribution for a product")
    public ResponseEntity<ApiResponse<ReviewSummaryResponse>> getReviewSummary(@PathVariable String productId) {
        return ResponseEntity.ok(ApiResponse.success(reviewService.getReviewSummary(productId)));
    }

    @GetMapping("/my")
    @Operation(summary = "Get my reviews")
    public ResponseEntity<ApiResponse<PagedResponse<ReviewResponse>>> getMyReviews(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                reviewService.getMyReviews(userId, PageRequest.of(page, size, Sort.by("createdAt").descending()))));
    }

    @DeleteMapping("/{reviewId}")
    @Operation(summary = "Delete my review")
    public ResponseEntity<ApiResponse<Void>> deleteReview(
            @PathVariable String reviewId,
            @RequestHeader("X-User-Id") String userId) {
        reviewService.deleteReview(reviewId, userId);
        return ResponseEntity.ok(ApiResponse.success("Review deleted", null));
    }

    @PostMapping("/{reviewId}/helpful")
    @Operation(summary = "Vote a review as helpful/not helpful")
    public ResponseEntity<ApiResponse<ReviewResponse>> voteHelpful(
            @PathVariable String reviewId,
            @RequestHeader("X-User-Id") String userId,
            @RequestBody Map<String, Boolean> body) {
        // BUG FIX: body.get("helpful") returns Boolean (nullable). Auto-unboxing to primitive
        // boolean throws NullPointerException if the key is absent. Explicit null-safe handling.
        Boolean helpfulValue = body.get("helpful");
        if (helpfulValue == null) {
            return ResponseEntity.badRequest().body(ApiResponse.error("'helpful' field is required (true/false)"));
        }
        return ResponseEntity.ok(ApiResponse.success(reviewService.voteHelpful(reviewId, userId, helpfulValue)));
    }

    @PatchMapping("/admin/{reviewId}/approve")
    @Operation(summary = "ADMIN: Approve a review")
    public ResponseEntity<ApiResponse<ReviewResponse>> approveReview(@PathVariable String reviewId) {
        return ResponseEntity.ok(ApiResponse.success("Review approved", reviewService.approveReview(reviewId)));
    }

    @GetMapping("/admin/pending")
    @Operation(summary = "ADMIN: Get all pending reviews for moderation")
    public ResponseEntity<ApiResponse<PagedResponse<ReviewResponse>>> getPendingReviews(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                reviewService.getPendingReviews(PageRequest.of(page, size, Sort.by("createdAt").ascending()))));
    }

    @PostMapping("/{reviewId}/seller-response")
    @Operation(summary = "SELLER: Respond to a review on your product")
    public ResponseEntity<ApiResponse<ReviewResponse>> sellerResponse(
            @PathVariable String reviewId,
            @RequestHeader("X-User-Id") String sellerId,
            @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(ApiResponse.success("Response added",
                reviewService.addSellerResponse(reviewId, sellerId, body.get("response"))));
    }
}
