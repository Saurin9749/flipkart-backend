package com.flipkart.payment.service;

import com.flipkart.common.dto.PagedResponse;
import com.flipkart.common.enums.PaymentStatus;
import com.flipkart.payment.dto.request.RefundRequest;
import com.flipkart.payment.dto.request.VerifyPaymentRequest;
import com.flipkart.payment.dto.response.CreatePaymentResponse;
import com.flipkart.payment.dto.response.PaymentResponse;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;

public interface PaymentService {

    CreatePaymentResponse createPayment(String orderId, BigDecimal amount, String userId);

    PaymentResponse verifyAndCapturePayment(VerifyPaymentRequest request);

    void processWebhook(String signature, String payload);

    PaymentResponse getPaymentByOrderId(String orderId);

    PaymentResponse getPaymentById(String paymentId);

    PagedResponse<PaymentResponse> getUserPayments(String userId, Pageable pageable);

    PaymentResponse initiateRefund(String paymentId, RefundRequest request);

    PagedResponse<PaymentResponse> getAllPayments(Pageable pageable);

    PagedResponse<PaymentResponse> getPaymentsByStatus(PaymentStatus status, Pageable pageable);

    Object getPaymentStats();
}