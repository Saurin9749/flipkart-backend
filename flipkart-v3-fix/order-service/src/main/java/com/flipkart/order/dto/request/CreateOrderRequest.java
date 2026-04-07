package com.flipkart.order.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class CreateOrderRequest {

    // BUG FIX 11: @NotNull alone allows items=[] (empty list) which passes validation
    // but then createOrder() produces an order with subtotal=0. @Size(min=1) prevents this.
    @NotNull @Valid @jakarta.validation.constraints.Size(min = 1, message = "Order must contain at least one item")
    private List<OrderItemRequest> items;

    @NotBlank(message = "Shipping address ID is required")
    private String addressId;

    private String couponCode;

    private String paymentMethod; // COD, ONLINE
}
