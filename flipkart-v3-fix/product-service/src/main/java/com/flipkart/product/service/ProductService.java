package com.flipkart.product.service;

import com.flipkart.common.dto.PagedResponse;
import com.flipkart.product.dto.request.ProductRequest;
import com.flipkart.product.dto.response.ProductResponse;
import com.flipkart.product.entity.ProductStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

public interface ProductService {
    ProductResponse createProduct(String sellerId, String sellerName, ProductRequest request);
    List<String> uploadProductImages(String productId, String sellerId, List<MultipartFile> images) throws IOException;
    void deleteProductImage(String productId, String sellerId, String imageUrl);
    ProductResponse getProductById(String productId);
    ProductResponse getProductBySlug(String slug);
    PagedResponse<ProductResponse> getAllProducts(Pageable pageable);
    PagedResponse<ProductResponse> getProductsByCategory(String categoryId, Pageable pageable);
    PagedResponse<ProductResponse> getSellerProducts(String sellerId, Pageable pageable);
    PagedResponse<ProductResponse> searchProducts(String query, Pageable pageable);
    PagedResponse<ProductResponse> filterProducts(String categoryId, BigDecimal minPrice, BigDecimal maxPrice, String brand, Pageable pageable);
    PagedResponse<ProductResponse> getFeaturedProducts(Pageable pageable);
    ProductResponse updateProduct(String productId, String sellerId, ProductRequest request);
    void updateProductStatus(String productId, String sellerId, ProductStatus status);
    void deleteProduct(String productId, String sellerId);
    List<String> getBrandsByCategory(String categoryId);
    Object getProductStats();
}
