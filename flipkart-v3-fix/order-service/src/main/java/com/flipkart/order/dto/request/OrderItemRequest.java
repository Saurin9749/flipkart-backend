package com.flipkart.order.dto.request;

import jakarta.validation.constraints.*;
import jakarta.validation.constraints.DecimalMax;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class OrderItemRequest {
    @NotBlank
    private String productId;
    @NotBlank
    private String productName;
    private String productImageUrl;
    private String brand;
    @NotBlank
    private String sellerId;
    private String sellerName;
    @NotNull @Min(1)
    private Integer quantity;
    // SECURITY NOTE: unitPrice is currently supplied by the client.
    // TODO: order-service should validate this against product-service price via a Feign/WebClient call.
    // Minimum validation prevents zero/negative price abuse, but price spoofing (e.g. ₹0.01) is still possible.
    @NotNull @DecimalMin("0.01") @DecimalMax("9999999.99")
    private BigDecimal unitPrice;
    private BigDecimal gstPercentage;
}
