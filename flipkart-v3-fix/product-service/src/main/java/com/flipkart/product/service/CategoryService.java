package com.flipkart.product.service;

import com.flipkart.product.dto.request.CategoryRequest;
import com.flipkart.product.dto.response.CategoryResponse;

import java.util.List;

public interface CategoryService {
    List<CategoryResponse> getAllRootCategories();
    CategoryResponse getCategoryById(String id);
    CategoryResponse getCategoryBySlug(String slug);
    List<CategoryResponse> getSubCategories(String parentId);
    CategoryResponse createCategory(CategoryRequest request);
    CategoryResponse updateCategory(String id, CategoryRequest request);
    void deleteCategory(String id);
}
