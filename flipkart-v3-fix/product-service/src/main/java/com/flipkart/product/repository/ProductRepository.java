package com.flipkart.product.repository;

import com.flipkart.product.entity.Product;
import com.flipkart.product.entity.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, String> {

    // IMPORTANT FIX for getProductById
    @EntityGraph(attributePaths = {"category", "imageUrls", "attributes"})
    Optional<Product> findById(String id);

    Optional<Product> findBySlug(String slug);

    boolean existsBySlug(String slug);


    @EntityGraph(attributePaths = {"category","imageUrls","attributes"})
    Page<Product> findByCategory_IdAndStatus(
            String categoryId,
            ProductStatus status,
            Pageable pageable
    );


    @EntityGraph(attributePaths = {"category","imageUrls","attributes"})
    Page<Product> findBySellerIdAndStatus(
            String sellerId,
            ProductStatus status,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"category","imageUrls","attributes"})
    Page<Product> findBySellerId(String sellerId, Pageable pageable);


    @EntityGraph(attributePaths = {"category","imageUrls","attributes"})
    Page<Product> findByStatus(ProductStatus status, Pageable pageable);


    @EntityGraph(attributePaths = {"category","imageUrls","attributes"})
    Page<Product> findByIsFeaturedTrueAndStatus(
            ProductStatus status,
            Pageable pageable
    );


    @EntityGraph(attributePaths = {"category","imageUrls","attributes"})
    @Query("""
        SELECT p FROM Product p
        WHERE p.status = com.flipkart.product.entity.ProductStatus.ACTIVE
        AND (
            LOWER(p.name) LIKE LOWER(CONCAT('%', :query, '%'))
            OR (p.brand IS NOT NULL AND LOWER(p.brand) LIKE LOWER(CONCAT('%', :query, '%')))
            OR (p.description IS NOT NULL AND LOWER(p.description) LIKE LOWER(CONCAT('%', :query, '%')))
            OR (p.tags IS NOT NULL AND LOWER(p.tags) LIKE LOWER(CONCAT('%', :query, '%')))
        )
    """)
    Page<Product> searchProducts(
            @Param("query") String query,
            Pageable pageable
    );


    @EntityGraph(attributePaths = {"category","imageUrls","attributes"})
    @Query("""
        SELECT p FROM Product p
        WHERE p.status = com.flipkart.product.entity.ProductStatus.ACTIVE
        AND (:categoryId IS NULL OR p.category.id = :categoryId)
        AND (:minPrice IS NULL OR p.sellingPrice >= :minPrice)
        AND (:maxPrice IS NULL OR p.sellingPrice <= :maxPrice)
        AND (:brand IS NULL OR LOWER(p.brand) LIKE LOWER(CONCAT('%', :brand, '%')))
    """)
    Page<Product> filterProducts(
            @Param("categoryId") String categoryId,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("brand") String brand,
            Pageable pageable
    );


    @Modifying
    @Query("""
        UPDATE Product p
        SET p.averageRating = :rating,
            p.totalRatings = :count
        WHERE p.id = :productId
    """)
    void updateRating(
            @Param("productId") String productId,
            @Param("rating") Double rating,
            @Param("count") Integer count
    );


    @Modifying
    @Query("""
        UPDATE Product p
        SET p.totalSold = p.totalSold + :quantity
        WHERE p.id = :productId
    """)
    void incrementTotalSold(
            @Param("productId") String productId,
            @Param("quantity") Integer quantity
    );


    long countByStatus(ProductStatus status);

    long countBySellerId(String sellerId);


    @Query("""
        SELECT DISTINCT p.brand
        FROM Product p
        WHERE p.category.id = :categoryId
        AND p.brand IS NOT NULL
        AND p.status = com.flipkart.product.entity.ProductStatus.ACTIVE
    """)
    List<String> findDistinctBrandsByCategoryId(
            @Param("categoryId") String categoryId
    );
}