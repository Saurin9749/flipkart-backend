package com.flipkart.order.dto.response;

import com.flipkart.order.entity.OrderItemStatus;
import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;

@Data
@Builder
public class OrderItemResponse {
    private String id;
    private String productId;
    private String productName;
    private String productImageUrl;
    private String brand;
    private String sellerId;
    private String sellerName;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal totalPrice;
    private BigDecimal gstPercentage;
    private OrderItemStatus status;
    private Boolean returnRequested;
}
