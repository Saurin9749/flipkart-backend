package com.flipkart.inventory.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class CreateInventoryRequest {
    @NotBlank private String productId;
    private String productName;
    private String sku;
    @NotNull @Min(0) private Integer quantity;
    private Integer reorderLevel;
    private String warehouseLocation;
}
