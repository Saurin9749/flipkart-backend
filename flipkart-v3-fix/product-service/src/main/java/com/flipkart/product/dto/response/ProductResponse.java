package com.flipkart.product.dto.response;

import com.flipkart.product.entity.ProductStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class ProductResponse {
    private String id;
    private String name;
    private String slug;
    private String description;
    private String shortDescription;
    private BigDecimal mrp;
    private BigDecimal sellingPrice;
    private BigDecimal discountPercentage;
    private String categoryId;
    private String categoryName;
    private String sellerId;
    private String sellerName;
    private String brand;
    private String sku;
    private ProductStatus status;
    private List<String> imageUrls;
    private Map<String, String> attributes;
    private String tags;
    private Double averageRating;
    private Integer totalRatings;
    private Integer totalSold;
    private Boolean isFeatured;
    private Boolean isReturnable;
    private Integer returnWindowDays;
    private String warranty;
    private Double weight;
    private String hsnCode;
    private BigDecimal gstPercentage;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
