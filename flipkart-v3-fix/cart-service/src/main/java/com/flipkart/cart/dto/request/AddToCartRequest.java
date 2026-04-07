package com.flipkart.cart.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class AddToCartRequest {
    @NotBlank private String productId;
    @NotBlank private String productName;
    private String productImageUrl;
    private String brand;
    @NotBlank private String sellerId;
    @NotNull @Min(1) @Max(10) private Integer quantity;
    @NotNull @DecimalMin("0.01") private BigDecimal unitPrice;
    private BigDecimal mrp;
}
