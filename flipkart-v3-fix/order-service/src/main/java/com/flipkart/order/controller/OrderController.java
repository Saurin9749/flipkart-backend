package com.flipkart.order.controller;

import com.flipkart.common.dto.ApiResponse;
import com.flipkart.common.dto.PagedResponse;
import com.flipkart.common.enums.OrderStatus;
import com.flipkart.order.dto.request.CreateOrderRequest;
import com.flipkart.order.dto.response.OrderResponse;
import com.flipkart.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@Tag(name = "Orders", description = "Order management with SAGA choreography")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @Operation(summary = "Create new order - triggers SAGA")
    public ResponseEntity<ApiResponse<OrderResponse>> createOrder(
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader("X-User-Email") String userEmail,
            @RequestHeader(value = "X-User-Name", defaultValue = "") String userName,
            @Valid @RequestBody CreateOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Order placed", orderService.createOrder(userId, userEmail, userName, request)));
    }

    @GetMapping
    @Operation(summary = "Get my orders")
    public ResponseEntity<ApiResponse<PagedResponse<OrderResponse>>> getMyOrders(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                orderService.getUserOrders(userId, PageRequest.of(page, size, Sort.by("createdAt").descending()))));
    }

    @GetMapping("/{orderId}")
    @Operation(summary = "Get order by ID")
    public ResponseEntity<ApiResponse<OrderResponse>> getOrderById(
            @PathVariable String orderId, @RequestHeader("X-User-Id") String userId) {
        return ResponseEntity.ok(ApiResponse.success(orderService.getOrderById(orderId, userId)));
    }

    @GetMapping("/number/{orderNumber}")
    @Operation(summary = "Get order by order number")
    public ResponseEntity<ApiResponse<OrderResponse>> getOrderByNumber(
            @PathVariable String orderNumber,
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader(value = "X-User-Role", defaultValue = "") String role) {
        OrderResponse order = orderService.getOrderByNumber(orderNumber);
        // Non-admin users may only retrieve their own orders
        if (!"ADMIN".equals(role) && !order.getUserId().equals(userId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.error("Access denied"));
        }
        return ResponseEntity.ok(ApiResponse.success(order));
    }

    @GetMapping("/my/status/{status}")
    @Operation(summary = "Get my orders by status")
    public ResponseEntity<ApiResponse<PagedResponse<OrderResponse>>> getOrdersByStatus(
            @RequestHeader("X-User-Id") String userId,
            @PathVariable OrderStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                orderService.getUserOrdersByStatus(userId, status, PageRequest.of(page, size))));
    }

    @PostMapping("/{orderId}/cancel")
    @Operation(summary = "Cancel an order")
    public ResponseEntity<ApiResponse<OrderResponse>> cancelOrder(
            @PathVariable String orderId,
            @RequestHeader("X-User-Id") String userId,
            @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(ApiResponse.success("Order cancelled",
                orderService.cancelOrder(orderId, userId, body.get("reason"))));
    }

    @PostMapping("/{orderId}/items/{itemId}/return")
    @Operation(summary = "Request item return")
    public ResponseEntity<ApiResponse<Void>> requestReturn(
            @PathVariable String orderId,
            @PathVariable String itemId,
            @RequestHeader("X-User-Id") String userId,
            @RequestBody Map<String, String> body) {
        orderService.requestReturn(orderId, itemId, userId, body.get("reason"));
        return ResponseEntity.ok(ApiResponse.success("Return request submitted", null));
    }

    // ─── Admin APIs ─────────────────────────────────────────────────

    @GetMapping("/admin/all")
    @Operation(summary = "ADMIN: Get all orders")
    public ResponseEntity<ApiResponse<PagedResponse<OrderResponse>>> getAllOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                orderService.getAllOrders(PageRequest.of(page, size, Sort.by("createdAt").descending()))));
    }

    @GetMapping("/admin/status/{status}")
    @Operation(summary = "ADMIN: Get orders by status")
    public ResponseEntity<ApiResponse<PagedResponse<OrderResponse>>> getOrdersByStatusAdmin(
            @PathVariable OrderStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                orderService.getOrdersByStatus(status, PageRequest.of(page, size))));
    }

    @GetMapping("/seller/my")
    @Operation(summary = "SELLER: Get orders containing my products")
    public ResponseEntity<ApiResponse<PagedResponse<OrderResponse>>> getSellerOrders(
            @RequestHeader("X-User-Id") String sellerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                orderService.getSellerOrders(sellerId, PageRequest.of(page, size))));
    }

    @PatchMapping("/admin/{orderId}/status")
    @Operation(summary = "ADMIN/SELLER: Update order status (e.g. mark as SHIPPED)")
    public ResponseEntity<ApiResponse<OrderResponse>> updateOrderStatus(
            @PathVariable String orderId,
            @RequestBody Map<String, String> body) {
        String statusStr = body.get("status");
        if (statusStr == null || statusStr.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("'status' field is required"));
        }
        OrderStatus newStatus;
        try {
            newStatus = OrderStatus.valueOf(statusStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Invalid status '" + statusStr
                            + "'. Valid values: " + java.util.Arrays.toString(OrderStatus.values())));
        }
        return ResponseEntity.ok(ApiResponse.success("Status updated",
                orderService.updateOrderStatus(orderId, newStatus,
                        body.get("trackingNumber"), body.get("logisticsProvider"))));
    }

    @GetMapping("/admin/stats")
    @Operation(summary = "ADMIN: Order statistics and revenue")
    public ResponseEntity<ApiResponse<Object>> getOrderStats() {
        return ResponseEntity.ok(ApiResponse.success(orderService.getOrderStats()));
    }
}
