package com.flipkart.common.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderCreatedEvent {
    private String eventId;
    private String orderId;
    private String userId;
    private String userEmail;
    private String userName;
    private BigDecimal totalAmount;
    private String currency;
    private List<OrderItemEvent> items;
    private String shippingAddress;
    private LocalDateTime createdAt;
}
