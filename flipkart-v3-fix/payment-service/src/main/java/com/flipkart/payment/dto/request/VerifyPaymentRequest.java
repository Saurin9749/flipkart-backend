package com.flipkart.payment.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class VerifyPaymentRequest {
    @NotBlank private String orderId;
    @NotBlank private String gatewayOrderId;
    @NotBlank private String gatewayPaymentId;
    @NotBlank private String gatewaySignature;
    private String paymentMethod;
}
