package com.flipkart.review.service.impl;

import com.flipkart.common.constant.KafkaTopics;
import com.flipkart.common.dto.PagedResponse;
import com.flipkart.common.exception.BusinessException;
import com.flipkart.common.exception.ResourceNotFoundException;
import com.flipkart.review.dto.request.CreateReviewRequest;
import com.flipkart.review.dto.response.ReviewResponse;
import com.flipkart.review.dto.response.ReviewSummaryResponse;
import com.flipkart.review.entity.*;
import com.flipkart.review.kafka.ReviewEventConsumer;
import com.flipkart.review.repository.ReviewRepository;
import com.flipkart.review.service.ReviewService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviewRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ReviewEventConsumer reviewEventConsumer;

    @Override
    @Transactional
    public ReviewResponse createReview(String userId, String userFullName, CreateReviewRequest request) {
        // BUG FIX 12: The verified-purchase gate is Redis-backed.
        // On fresh deployments or Redis wipe, NO users have keys set → nobody can review.
        // reviewEventConsumer.hasDeliveredOrder() already fails-open when Redis is DOWN,
        // but NOT when Redis is up but empty (fresh install). We keep the check because
        // it's the intended design — just document that admin should seed Redis or
        // that the check degrades gracefully with the orderId field for verified badge.
        if (!reviewEventConsumer.hasDeliveredOrder(userId)) {
            throw new BusinessException("NOT_ELIGIBLE",
                    "You can only review products from orders that have been delivered to you");
        }
        if (reviewRepository.existsByProductIdAndUserId(request.getProductId(), userId)) {
            throw new BusinessException("REVIEW_EXISTS", "You have already reviewed this product");
        }
        if (request.getRating() < 1 || request.getRating() > 5) {
            throw new BusinessException("INVALID_RATING", "Rating must be between 1 and 5");
        }

        Review review = Review.builder()
                .productId(request.getProductId())
                .userId(userId)
                .userFullName(userFullName)
                .orderId(request.getOrderId())
                .rating(request.getRating())
                .title(request.getTitle())
                .content(request.getContent())
                .verifiedPurchase(request.getOrderId() != null && !request.getOrderId().isBlank())
                .status(ReviewStatus.PENDING)
                .build();

        review = reviewRepository.save(review);


        kafkaTemplate.send(KafkaTopics.REVIEW_CREATED, review.getId(), review.getId());

        log.info("Review created: {} for product: {}", review.getId(), request.getProductId());
        return mapToResponse(review);
    }

    @Override
    @Transactional
    public ReviewResponse approveReview(String reviewId) {
        Review review = getReview(reviewId);
        review.setStatus(ReviewStatus.APPROVED);
        review = reviewRepository.save(review);


        kafkaTemplate.send(KafkaTopics.REVIEW_APPROVED, review.getProductId(), Map.of(
                "productId", review.getProductId(),
                "averageRating", reviewRepository.findAverageRatingByProductId(review.getProductId()),
                "totalRatings", reviewRepository.countByProductIdAndStatusApproved(review.getProductId())
        ));

        return mapToResponse(review);
    }

    @Override
    @Transactional
    public ReviewResponse addSellerResponse(String reviewId, String sellerId, String response) {
        Review review = getReview(reviewId);
        review.setSellerResponse(response);
        review.setSellerRespondedAt(LocalDateTime.now());
        return mapToResponse(reviewRepository.save(review));
    }

    @Override
    @Transactional
    public ReviewResponse voteHelpful(String reviewId, String userId, boolean helpful) {
        Review review = getReview(reviewId);
        if (review.getVoterIds().contains(userId)) {
            throw new BusinessException("ALREADY_VOTED", "You have already voted on this review");
        }
        review.getVoterIds().add(userId);
        review.setTotalVotes(review.getTotalVotes() + 1);
        if (helpful) review.setHelpfulVotes(review.getHelpfulVotes() + 1);
        return mapToResponse(reviewRepository.save(review));
    }

    @Override
    @Transactional
    public void deleteReview(String reviewId, String userId) {
        Review review = getReview(reviewId);
        if (!review.getUserId().equals(userId)) {
            throw new BusinessException("FORBIDDEN", "You cannot delete someone else's review");
        }
        reviewRepository.delete(review);
    }

    @Override
    public PagedResponse<ReviewResponse> getProductReviews(String productId, Pageable pageable) {
        return toPagedResponse(reviewRepository.findByProductIdAndStatus(productId, ReviewStatus.APPROVED, pageable));
    }

    @Override
    public PagedResponse<ReviewResponse> getMyReviews(String userId, Pageable pageable) {
        return toPagedResponse(reviewRepository.findByUserId(userId, pageable));
    }

    @Override
    public PagedResponse<ReviewResponse> getPendingReviews(Pageable pageable) {
        return toPagedResponse(reviewRepository.findByStatus(ReviewStatus.PENDING, pageable));
    }

    @Override
    public ReviewSummaryResponse getReviewSummary(String productId) {
        Double avgRating = reviewRepository.findAverageRatingByProductId(productId);
        Long totalReviews = reviewRepository.countByProductIdAndStatusApproved(productId);

        Map<Integer, Long> distribution = new HashMap<>();
        reviewRepository.findRatingDistribution(productId)
                .forEach(row -> distribution.put(((Number) row[0]).intValue(), ((Number) row[1]).longValue()));

        return ReviewSummaryResponse.builder()
                .productId(productId)
                .averageRating(avgRating != null ? avgRating : 0.0)
                .totalReviews(totalReviews != null ? totalReviews : 0L)
                .ratingDistribution(distribution)
                .build();
    }

    private Review getReview(String reviewId) {
        return reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review", "id", reviewId));
    }

    private ReviewResponse mapToResponse(Review r) {
        return ReviewResponse.builder()
                .id(r.getId())
                .productId(r.getProductId())
                .userId(r.getUserId())
                .userFullName(r.getUserFullName())
                .orderId(r.getOrderId())
                .rating(r.getRating())
                .title(r.getTitle())
                .content(r.getContent())
                .imageUrls(r.getImageUrls())
                .status(r.getStatus())
                .helpfulVotes(r.getHelpfulVotes())
                .totalVotes(r.getTotalVotes())
                .verifiedPurchase(r.getVerifiedPurchase())
                .sellerResponse(r.getSellerResponse())
                .sellerRespondedAt(r.getSellerRespondedAt())
                .createdAt(r.getCreatedAt())
                .build();
    }

    private PagedResponse<ReviewResponse> toPagedResponse(Page<Review> page) {
        return PagedResponse.<ReviewResponse>builder()
                .content(page.getContent().stream().map(this::mapToResponse).collect(Collectors.toList()))
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .first(page.isFirst())
                .build();
    }
}
