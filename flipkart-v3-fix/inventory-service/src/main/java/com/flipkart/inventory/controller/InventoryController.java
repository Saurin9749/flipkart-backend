package com.flipkart.inventory.controller;

import com.flipkart.common.dto.ApiResponse;
import com.flipkart.common.dto.PagedResponse;
import com.flipkart.inventory.dto.request.CreateInventoryRequest;
import com.flipkart.inventory.dto.response.InventoryResponse;
import com.flipkart.inventory.service.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/inventory")
@RequiredArgsConstructor
@Tag(name = "Inventory", description = "Stock management - SAGA participant")
public class InventoryController {

    private final InventoryService inventoryService;

    // ================= CREATE =================
    @PostMapping
    @Operation(summary = "Create inventory for a product")
    public ResponseEntity<ApiResponse<InventoryResponse>> createInventory(
            @RequestHeader("X-User-Id") String sellerId,
            @RequestHeader(value = "X-User-Role", defaultValue = "") String role,
            @Valid @RequestBody CreateInventoryRequest request) {

        if (!"SELLER".equals(role) && !"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.error("Only SELLER or ADMIN can create inventory"));
        }

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Inventory created",
                        inventoryService.createInventory(sellerId, request)));
    }

    // ================= GET BY PRODUCT ID =================
    @GetMapping("/product/{productId}")
    @Operation(summary = "Get inventory by product ID")
    public ResponseEntity<ApiResponse<InventoryResponse>> getInventoryByProduct(
            @PathVariable("productId") String productId) {

        return ResponseEntity.ok(
                ApiResponse.success(inventoryService.getInventoryByProductId(productId))
        );
    }

    // ================= GET MY INVENTORY =================
    @GetMapping("/my")
    @Operation(summary = "SELLER: Get my inventory")
    public ResponseEntity<ApiResponse<PagedResponse<InventoryResponse>>> getMyInventory(
            @RequestHeader("X-User-Id") String sellerId,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        inventoryService.getSellerInventory(sellerId, PageRequest.of(page, size))
                )
        );
    }

    // ================= UPDATE STOCK =================
    @PatchMapping("/product/{productId}/stock")
    @Operation(summary = "Update stock (ADD or SET quantity)")
    public ResponseEntity<ApiResponse<InventoryResponse>> updateStock(
            @PathVariable("productId") String productId,
            @RequestHeader(value = "X-User-Role", defaultValue = "") String role,
            @RequestBody Map<String, Object> body) {

        if (!"SELLER".equals(role) && !"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.error("Only SELLER or ADMIN can update stock"));
        }

        Object rawQty = body.get("quantity");
        if (rawQty == null) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("quantity is required"));
        }

        int quantity;
        try {
            quantity = ((Number) rawQty).intValue();
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("quantity must be a number"));
        }

        String operation = body.get("operation") instanceof String s ? s : "ADD";

        return ResponseEntity.ok(
                ApiResponse.success("Stock updated",
                        inventoryService.updateStock(productId, quantity, operation))
        );
    }

    // ================= LOW STOCK =================
    @GetMapping("/my/low-stock")
    @Operation(summary = "SELLER: Get low-stock alerts")
    public ResponseEntity<ApiResponse<List<InventoryResponse>>> getLowStock(
            @RequestHeader("X-User-Id") String sellerId) {

        return ResponseEntity.ok(
                ApiResponse.success(inventoryService.getLowStockItems(sellerId))
        );
    }
}