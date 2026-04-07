package com.flipkart.payment.dto.response;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class CreatePaymentResponse {

    private String paymentId;
    private String gatewayOrderId;
    private BigDecimal amount;
    private String currency;
}