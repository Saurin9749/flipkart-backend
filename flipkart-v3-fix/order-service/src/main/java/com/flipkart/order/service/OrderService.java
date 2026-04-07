package com.flipkart.order.service;

import com.flipkart.common.dto.PagedResponse;
import com.flipkart.common.enums.OrderStatus;
import com.flipkart.order.dto.request.CreateOrderRequest;
import com.flipkart.order.dto.response.OrderResponse;
import org.springframework.data.domain.Pageable;

public interface OrderService {

    OrderResponse createOrder(String userId, String userEmail, String userName, CreateOrderRequest request);

    OrderResponse getOrderById(String orderId, String userId);

    OrderResponse getOrderByNumber(String orderNumber);

    PagedResponse<OrderResponse> getUserOrders(String userId, Pageable pageable);

    PagedResponse<OrderResponse> getUserOrdersByStatus(String userId, OrderStatus status, Pageable pageable);

    PagedResponse<OrderResponse> getAllOrders(Pageable pageable);

    PagedResponse<OrderResponse> getOrdersByStatus(OrderStatus status, Pageable pageable);

    PagedResponse<OrderResponse> getSellerOrders(String sellerId, Pageable pageable);

    OrderResponse cancelOrder(String orderId, String userId, String reason);

    OrderResponse updateOrderStatus(String orderId, OrderStatus status, String trackingNumber, String logisticsProvider);

    void requestReturn(String orderId, String itemId, String userId, String reason);

    Object getOrderStats();
}