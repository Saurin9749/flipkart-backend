package com.flipkart.inventory.service;

import com.flipkart.common.dto.PagedResponse;
import com.flipkart.inventory.dto.request.CreateInventoryRequest;
import com.flipkart.inventory.dto.response.InventoryResponse;
import org.springframework.data.domain.Pageable;
import java.util.List;

public interface InventoryService {
    InventoryResponse createInventory(String sellerId, CreateInventoryRequest request);
    InventoryResponse updateStock(String productId, int quantity, String operation);
    InventoryResponse getInventoryByProductId(String productId);
    PagedResponse<InventoryResponse> getSellerInventory(String sellerId, Pageable pageable);
    List<InventoryResponse> getLowStockItems(String sellerId);
}
