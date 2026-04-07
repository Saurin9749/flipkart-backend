package com.flipkart.product.repository;

import com.flipkart.product.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, String> {

    // Root categories
    List<Category> findByParentIsNullAndIsActiveTrueOrderBySortOrderAsc();

    // Subcategories
    List<Category> findByParent_IdAndIsActiveTrueOrderBySortOrderAsc(String parentId);

    // Get category by slug
    Optional<Category> findBySlugAndIsActiveTrue(String slug);

    // Slug existence check
    boolean existsBySlug(String slug);

    // Check if category has children
    boolean existsByParent_IdAndIsActiveTrue(String parentId);
}