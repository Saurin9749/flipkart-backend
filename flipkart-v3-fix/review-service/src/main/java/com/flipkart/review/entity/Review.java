package com.flipkart.review.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "reviews", indexes = {
        @Index(name = "idx_review_product", columnList = "productId"),
        @Index(name = "idx_review_user", columnList = "userId")
}, uniqueConstraints = @UniqueConstraint(columnNames = {"productId", "userId"}))
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class Review {

    @Id @UuidGenerator
    private String id;

    @Column(nullable = false)
    private String productId;

    @Column(nullable = false)
    private String userId;

    private String userFullName;
    private String userProfileImageUrl;

    private String orderId;  // Order ID for verified purchase (nullable)

    @Column(nullable = false)
    private Integer rating;  // 1-5

    private String title;

    @Column(columnDefinition = "TEXT")
    private String content;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "review_images", joinColumns = @JoinColumn(name = "review_id"))
    @Column(name = "image_url")
    @Builder.Default
    private List<String> imageUrls = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private ReviewStatus status = ReviewStatus.PENDING;

    @Builder.Default
    private Integer helpfulVotes = 0;

    @Builder.Default
    private Integer totalVotes = 0;

    /** Tracks which users have already voted to prevent duplicate votes. */
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "review_voters", joinColumns = @JoinColumn(name = "review_id"))
    @Column(name = "user_id")
    @Builder.Default
    private java.util.Set<String> voterIds = new java.util.HashSet<>();

    private Boolean verifiedPurchase;

    @Builder.Default
    private Boolean isSellerResponse = false;

    private String sellerResponse;
    private LocalDateTime sellerRespondedAt;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
