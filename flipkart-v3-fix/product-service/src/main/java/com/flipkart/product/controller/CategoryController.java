package com.flipkart.product.controller;

import com.flipkart.common.dto.ApiResponse;
import com.flipkart.product.dto.request.CategoryRequest;
import com.flipkart.product.dto.response.CategoryResponse;
import com.flipkart.product.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
@Validated
@Tag(name = "Categories", description = "Product category management")
public class CategoryController {

    private final CategoryService categoryService;

    // GET ALL ROOT CATEGORIES
    @GetMapping
    @Operation(summary = "Get all root categories with subcategories")
    public ResponseEntity<ApiResponse<List<CategoryResponse>>> getAllCategories() {

        List<CategoryResponse> response =
                categoryService.getAllRootCategories();

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    // GET CATEGORY BY SLUG
    @GetMapping("/slug/{slug}")
    @Operation(summary = "Get category by slug")
    public ResponseEntity<ApiResponse<CategoryResponse>> getCategoryBySlug(
            @PathVariable("slug") String slug) {

        CategoryResponse response =
                categoryService.getCategoryBySlug(slug);

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    // GET CATEGORY BY ID
    @GetMapping("/{id}")
    @Operation(summary = "Get category by ID")
    public ResponseEntity<ApiResponse<CategoryResponse>> getCategoryById(
            @PathVariable("id") String id) {

        CategoryResponse response =
                categoryService.getCategoryById(id);

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    // GET SUBCATEGORIES
    @GetMapping("/{id}/subcategories")
    @Operation(summary = "Get subcategories of a category")
    public ResponseEntity<ApiResponse<List<CategoryResponse>>> getSubCategories(
            @PathVariable("id") String id) {

        List<CategoryResponse> response =
                categoryService.getSubCategories(id);

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    // CREATE CATEGORY
    @PostMapping
    @Operation(summary = "ADMIN: Create a new category")
    public ResponseEntity<ApiResponse<CategoryResponse>> createCategory(
            @Valid @RequestBody CategoryRequest request) {

        CategoryResponse response =
                categoryService.createCategory(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Category created successfully",
                        response
                ));
    }

    // UPDATE CATEGORY
    @PutMapping("/{id}")
    @Operation(summary = "ADMIN: Update a category")
    public ResponseEntity<ApiResponse<CategoryResponse>> updateCategory(
            @PathVariable("id") String id,
            @Valid @RequestBody CategoryRequest request) {

        CategoryResponse response =
                categoryService.updateCategory(id, request);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Category updated successfully",
                        response
                ));
    }

    // DELETE CATEGORY
    @DeleteMapping("/{id}")
    @Operation(summary = "ADMIN: Delete a category")
    public ResponseEntity<ApiResponse<Void>> deleteCategory(
            @PathVariable("id") String id) {

        categoryService.deleteCategory(id);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Category deleted successfully",
                        null
                ));
    }
}