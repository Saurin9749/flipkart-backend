package com.flipkart.review.repository;

import com.flipkart.review.entity.Review;
import com.flipkart.review.entity.ReviewStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface ReviewRepository extends JpaRepository<Review, String> {
    Page<Review> findByProductIdAndStatus(String productId, ReviewStatus status, Pageable pageable);
    Page<Review> findByUserId(String userId, Pageable pageable);
    Optional<Review> findByProductIdAndUserId(String productId, String userId);
    boolean existsByProductIdAndUserId(String productId, String userId);
    Page<Review> findByStatus(ReviewStatus status, Pageable pageable);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.productId = :productId AND r.status = 'APPROVED'")
    Double findAverageRatingByProductId(@Param("productId") String productId);

    @Query("SELECT COUNT(r) FROM Review r WHERE r.productId = :productId AND r.status = 'APPROVED'")
    Long countByProductIdAndStatusApproved(@Param("productId") String productId);

    @Query("SELECT r.rating, COUNT(r) FROM Review r WHERE r.productId = :productId AND r.status = 'APPROVED' GROUP BY r.rating")
    java.util.List<Object[]> findRatingDistribution(@Param("productId") String productId);
}
