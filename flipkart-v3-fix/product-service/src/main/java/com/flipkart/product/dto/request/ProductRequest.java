package com.flipkart.product.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Map;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ProductRequest {

    @NotBlank(message = "Product name is required")
    @Size(min = 3, max = 200, message = "Product name must be between 3 and 200 characters")
    private String name;

    @Size(max = 2000)
    private String description;

    @Size(max = 500)
    private String shortDescription;

    @NotNull(message = "MRP is required")
    @DecimalMin(value = "0.01", message = "MRP must be greater than 0")
    private BigDecimal mrp;

    @NotNull(message = "Selling price is required")
    @DecimalMin(value = "0.01", message = "Selling price must be greater than 0")
    private BigDecimal sellingPrice;

    @NotBlank(message = "Category ID is required")
    private String categoryId;

    @Size(max = 120)
    private String brand;

    @Size(max = 120)
    private String sku;

    private Map<
            @Size(max = 100) String,
            @Size(max = 500) String
            > attributes;

    @Size(max = 300)
    private String tags;

    private Boolean isFeatured;

    private Boolean isReturnable;

    @Min(value = 0, message = "Return window must be >= 0")
    @Max(value = 30, message = "Return window cannot exceed 30 days")
    private Integer returnWindowDays;

    @Size(max = 200)
    private String warranty;

    @PositiveOrZero
    private Double weight;

    @PositiveOrZero
    private Double length;

    @PositiveOrZero
    private Double width;

    @PositiveOrZero
    private Double height;

    @Size(max = 20)
    private String hsnCode;

    @DecimalMin(value = "0", message = "GST cannot be negative")
    @DecimalMax(value = "100", message = "GST cannot exceed 100")
    private BigDecimal gstPercentage;
}