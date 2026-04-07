package com.flipkart.order.dto.response;

import com.flipkart.common.enums.OrderStatus;
import com.flipkart.common.enums.PaymentStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class OrderResponse {
    private String id;
    private String orderNumber;
    private String userId;
    private OrderStatus status;
    private BigDecimal subtotal;
    private BigDecimal shippingCharge;
    private BigDecimal taxAmount;
    private BigDecimal discountAmount;
    private BigDecimal totalAmount;
    private String currency;

    private String shippingFullName;
    private String shippingPhone;
    private String shippingAddressLine1;
    private String shippingCity;
    private String shippingState;
    private String shippingPincode;

    private String paymentId;
    private String paymentMethod;
    private PaymentStatus paymentStatus;
    private String couponCode;

    private String trackingNumber;
    private String logisticsProvider;
    private String trackingUrl;

    private LocalDateTime confirmedAt;
    private LocalDateTime shippedAt;
    private LocalDateTime deliveredAt;
    private LocalDateTime cancelledAt;

    private List<OrderItemResponse> items;
    private LocalDateTime createdAt;
}
