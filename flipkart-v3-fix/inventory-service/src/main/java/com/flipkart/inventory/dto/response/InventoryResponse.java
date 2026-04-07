package com.flipkart.inventory.dto.response;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data @Builder
public class InventoryResponse {
    private String id;
    private String productId;
    private String sellerId;
    private String productName;
    private String sku;
    private Integer totalQuantity;
    private Integer reservedQuantity;
    private Integer availableQuantity;
    private Integer soldQuantity;
    private Integer reorderLevel;
    private String warehouseLocation;
    private Boolean lowStock;
    private LocalDateTime updatedAt;
}
