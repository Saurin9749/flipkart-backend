package com.flipkart.payment.dto.response;

import com.flipkart.common.enums.PaymentStatus;
import com.flipkart.payment.entity.PaymentMethod;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class PaymentResponse {

    private String paymentId;
    private String orderId;

    private BigDecimal amount;

    private String currency;

    private PaymentStatus status;

    private PaymentMethod paymentMethod;

    private String gatewayPaymentId;

    private LocalDateTime createdAt;
}