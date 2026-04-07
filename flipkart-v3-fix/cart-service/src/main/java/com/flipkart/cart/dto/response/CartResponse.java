package com.flipkart.cart.dto.response;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data @Builder
public class CartResponse {
    private String userId;
    private List<CartItemResponse> items;
    private int itemCount;
    private int totalQuantity;
    private BigDecimal subtotal;
    private BigDecimal totalMrp;
    private BigDecimal savings;

    @Data @Builder
    public static class CartItemResponse {
        private String id;
        private String productId;
        private String productName;
        private String productImageUrl;
        private String brand;
        private String sellerId;
        private int quantity;
        private BigDecimal unitPrice;
        private BigDecimal mrp;
        private BigDecimal totalPrice;
    }
}
