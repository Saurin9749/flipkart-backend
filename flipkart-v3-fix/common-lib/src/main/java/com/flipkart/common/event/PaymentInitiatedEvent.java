package com.flipkart.common.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentInitiatedEvent {
    private String eventId;
    private String orderId;
    private String userId;
    private String userEmail;
    private BigDecimal amount;
    private String currency;
    private String paymentMethod;
    private LocalDateTime initiatedAt;
}
