package com.flipkart.product.controller;

import com.flipkart.common.dto.ApiResponse;
import com.flipkart.common.dto.PagedResponse;
import com.flipkart.product.dto.request.ProductRequest;
import com.flipkart.product.dto.response.ProductResponse;
import com.flipkart.product.entity.ProductStatus;
import com.flipkart.product.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@Tag(name = "Products", description = "Product catalog management")
public class ProductController {

    private final ProductService productService;

    @GetMapping("/api/v1/products")
    @Operation(summary = "Get all active products")
    public ResponseEntity<ApiResponse<PagedResponse<ProductResponse>>> getAllProducts(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "sortBy", defaultValue = "createdAt") String sortBy,
            @RequestParam(name = "sortDir", defaultValue = "desc") String sortDir) {

        Sort sort = sortDir.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();

        return ResponseEntity.ok(ApiResponse.success(
                productService.getAllProducts(PageRequest.of(page, size, sort))));
    }

    @GetMapping("/api/v1/products/{productId}")
    @Operation(summary = "Get product by ID")
    public ResponseEntity<ApiResponse<ProductResponse>> getProductById(
            @PathVariable(name = "productId") String productId) {

        return ResponseEntity.ok(ApiResponse.success(productService.getProductById(productId)));
    }

    @GetMapping("/api/v1/products/slug/{slug}")
    @Operation(summary = "Get product by slug (SEO-friendly URL)")
    public ResponseEntity<ApiResponse<ProductResponse>> getProductBySlug(
            @PathVariable(name = "slug") String slug) {

        return ResponseEntity.ok(ApiResponse.success(productService.getProductBySlug(slug)));
    }

    @GetMapping("/api/v1/products/featured")
    @Operation(summary = "Get featured products")
    public ResponseEntity<ApiResponse<PagedResponse<ProductResponse>>> getFeaturedProducts(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size) {

        return ResponseEntity.ok(ApiResponse.success(
                productService.getFeaturedProducts(PageRequest.of(page, size))));
    }

    @GetMapping("/api/v1/search/products")
    @Operation(summary = "Full-text search across products")
    public ResponseEntity<ApiResponse<PagedResponse<ProductResponse>>> searchProducts(
            @RequestParam(name = "q") String q,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {

        return ResponseEntity.ok(ApiResponse.success(
                productService.searchProducts(q, PageRequest.of(page, size))));
    }

    @GetMapping("/api/v1/products/filter")
    @Operation(summary = "Filter products by category, price range, brand")
    public ResponseEntity<ApiResponse<PagedResponse<ProductResponse>>> filterProducts(
            @RequestParam(name = "categoryId", required = false) String categoryId,
            @RequestParam(name = "minPrice", required = false) BigDecimal minPrice,
            @RequestParam(name = "maxPrice", required = false) BigDecimal maxPrice,
            @RequestParam(name = "brand", required = false) String brand,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "sortBy", defaultValue = "sellingPrice") String sortBy,
            @RequestParam(name = "sortDir", defaultValue = "asc") String sortDir) {

        Sort sort = sortDir.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();

        return ResponseEntity.ok(ApiResponse.success(
                productService.filterProducts(categoryId, minPrice, maxPrice, brand, PageRequest.of(page, size, sort))));
    }

    @GetMapping("/api/v1/categories/{categoryId}/products")
    @Operation(summary = "Get products by category")
    public ResponseEntity<ApiResponse<PagedResponse<ProductResponse>>> getProductsByCategory(
            @PathVariable(name = "categoryId") String categoryId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {

        return ResponseEntity.ok(ApiResponse.success(
                productService.getProductsByCategory(categoryId, PageRequest.of(page, size))));
    }

    @GetMapping("/api/v1/categories/{categoryId}/brands")
    @Operation(summary = "Get available brands in a category")
    public ResponseEntity<ApiResponse<List<String>>> getBrandsByCategory(
            @PathVariable(name = "categoryId") String categoryId) {

        return ResponseEntity.ok(ApiResponse.success(productService.getBrandsByCategory(categoryId)));
    }

    @PostMapping("/api/v1/admin/products")
    @Operation(summary = "SELLER: Create a new product")
    public ResponseEntity<ApiResponse<ProductResponse>> createProduct(
            @RequestHeader("X-User-Id") String sellerId,
            @RequestHeader(value = "X-User-Name", defaultValue = "") String sellerName,
            @Valid @RequestBody ProductRequest request) {

        ProductResponse response = productService.createProduct(sellerId, sellerName, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Product created", response));
    }

    @PutMapping("/api/v1/admin/products/{productId}")
    @Operation(summary = "SELLER: Update product details")
    public ResponseEntity<ApiResponse<ProductResponse>> updateProduct(
            @PathVariable(name = "productId") String productId,
            @RequestHeader("X-User-Id") String sellerId,
            @RequestBody ProductRequest request) {

        return ResponseEntity.ok(ApiResponse.success("Product updated",
                productService.updateProduct(productId, sellerId, request)));
    }

    @PostMapping(value = "/api/v1/admin/products/{productId}/images",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "SELLER: Upload product images to S3")
    public ResponseEntity<ApiResponse<List<String>>> uploadProductImages(
            @PathVariable(name = "productId") String productId,
            @RequestHeader("X-User-Id") String sellerId,
            @RequestPart("images") List<MultipartFile> images) throws IOException {

        List<String> imageUrls = productService.uploadProductImages(productId, sellerId, images);
        return ResponseEntity.ok(ApiResponse.success("Images uploaded to S3", imageUrls));
    }

    @DeleteMapping("/api/v1/admin/products/{productId}/images")
    @Operation(summary = "SELLER: Delete a product image from S3")
    public ResponseEntity<ApiResponse<Void>> deleteProductImage(
            @PathVariable(name = "productId") String productId,
            @RequestHeader("X-User-Id") String sellerId,
            @RequestBody Map<String, String> body) {

        productService.deleteProductImage(productId, sellerId, body.get("imageUrl"));
        return ResponseEntity.ok(ApiResponse.success("Image deleted", null));
    }

    @PatchMapping("/api/v1/admin/products/{productId}/status")
    @Operation(summary = "SELLER/ADMIN: Update product status")
    public ResponseEntity<ApiResponse<Void>> updateProductStatus(
            @PathVariable(name = "productId") String productId,
            @RequestHeader("X-User-Id") String sellerId,
            @RequestBody Map<String, String> body) {

        String statusStr = body.get("status");

        if (statusStr == null || statusStr.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("'status' field is required"));
        }

        ProductStatus ps;
        try {
            ps = ProductStatus.valueOf(statusStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(
                    "Invalid status '" + statusStr +
                            "'. Valid: DRAFT, PENDING_APPROVAL, ACTIVE, INACTIVE, OUT_OF_STOCK, DISCONTINUED"));
        }

        productService.updateProductStatus(productId, sellerId, ps);
        return ResponseEntity.ok(ApiResponse.success("Status updated", null));
    }

    @DeleteMapping("/api/v1/admin/products/{productId}")
    @Operation(summary = "SELLER: Soft delete product")
    public ResponseEntity<ApiResponse<Void>> deleteProduct(
            @PathVariable(name = "productId") String productId,
            @RequestHeader("X-User-Id") String sellerId) {

        productService.deleteProduct(productId, sellerId);
        return ResponseEntity.ok(ApiResponse.success("Product deleted", null));
    }

    @GetMapping("/api/v1/admin/products/my")
    @Operation(summary = "SELLER: Get my own products")
    public ResponseEntity<ApiResponse<PagedResponse<ProductResponse>>> getMyProducts(
            @RequestHeader("X-User-Id") String sellerId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {

        return ResponseEntity.ok(ApiResponse.success(
                productService.getSellerProducts(sellerId, PageRequest.of(page, size))));
    }

    @GetMapping("/api/v1/admin/products/stats")
    @Operation(summary = "ADMIN: Get product statistics")
    public ResponseEntity<ApiResponse<Object>> getProductStats() {

        return ResponseEntity.ok(ApiResponse.success(productService.getProductStats()));
    }
}