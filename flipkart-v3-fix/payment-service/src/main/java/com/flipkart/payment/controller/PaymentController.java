package com.flipkart.payment.controller;

import com.flipkart.common.dto.ApiResponse;
import com.flipkart.common.dto.PagedResponse;
import com.flipkart.common.enums.PaymentStatus;
import com.flipkart.payment.dto.request.*;
import com.flipkart.payment.dto.response.CreatePaymentResponse;
import com.flipkart.payment.dto.response.PaymentResponse;
import com.flipkart.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Payments", description = "Mock payment processing — no real gateway credentials required")
public class PaymentController {

    private final PaymentService paymentService;

    // ------------------------------------------------
    // STEP 1: Create payment order (call after placing order)
    // ------------------------------------------------
    @PostMapping("/create")
    @Operation(summary = "Create a mock payment order (Step 1 of checkout)")
    public ResponseEntity<ApiResponse<CreatePaymentResponse>> createPayment(
            @RequestParam String orderId,
            @RequestParam BigDecimal amount,
            @RequestHeader("X-User-Id") String userId) {
        return ResponseEntity.ok(ApiResponse.success("Payment order created",
                paymentService.createPayment(orderId, amount, userId)));
    }

    // ------------------------------------------------
    // STEP 2: Verify / complete payment
    // ------------------------------------------------
    @PostMapping("/verify")
    @Operation(summary = "Verify and complete mock payment (Step 2 of checkout). " +
            "Set gatewayPaymentId to any value to succeed, or prefix with FAIL_ to simulate failure.")
    public ResponseEntity<ApiResponse<PaymentResponse>> verifyPayment(
            @Valid @RequestBody VerifyPaymentRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Payment verified",
                paymentService.verifyAndCapturePayment(request)));
    }

    // ------------------------------------------------
    // GET BY ORDER
    // ------------------------------------------------
    @GetMapping("/order/{orderId}")
    @Operation(summary = "Get payment details by order ID")
    public ResponseEntity<ApiResponse<PaymentResponse>> getPaymentByOrderId(@PathVariable String orderId) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.getPaymentByOrderId(orderId)));
    }

    // ------------------------------------------------
    // GET BY PAYMENT ID
    // ------------------------------------------------
    @GetMapping("/{paymentId}")
    @Operation(summary = "Get payment by payment ID")
    public ResponseEntity<ApiResponse<PaymentResponse>> getPaymentById(@PathVariable String paymentId) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.getPaymentById(paymentId)));
    }

    // ------------------------------------------------
    // MY PAYMENT HISTORY
    // ------------------------------------------------
    @GetMapping("/my")
    @Operation(summary = "Get my payment history")
    public ResponseEntity<ApiResponse<PagedResponse<PaymentResponse>>> getMyPayments(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                paymentService.getUserPayments(userId,
                        PageRequest.of(page, size, Sort.by("createdAt").descending()))));
    }

    // ------------------------------------------------
    // REFUND
    // ------------------------------------------------
    @PostMapping("/{paymentId}/refund")
    @Operation(summary = "Initiate mock refund for a payment")
    public ResponseEntity<ApiResponse<PaymentResponse>> initiateRefund(
            @PathVariable String paymentId,
            @Valid @RequestBody RefundRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Refund initiated",
                paymentService.initiateRefund(paymentId, request)));
    }

    // ------------------------------------------------
    // ADMIN
    // ------------------------------------------------
    @GetMapping("/favicon.ico")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void favicon() {}

    @GetMapping("/admin/all")
    @Operation(summary = "ADMIN: Get all payments")
    public ResponseEntity<ApiResponse<PagedResponse<PaymentResponse>>> getAllPayments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                paymentService.getAllPayments(PageRequest.of(page, size, Sort.by("createdAt").descending()))));
    }

    @GetMapping("/admin/status/{status}")
    @Operation(summary = "ADMIN: Get payments by status")
    public ResponseEntity<ApiResponse<PagedResponse<PaymentResponse>>> getPaymentsByStatus(
            @PathVariable PaymentStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                paymentService.getPaymentsByStatus(status, PageRequest.of(page, size))));
    }

    @GetMapping("/admin/stats")
    @Operation(summary = "ADMIN: Payment statistics")
    public ResponseEntity<ApiResponse<Object>> getStats() {
        return ResponseEntity.ok(ApiResponse.success(paymentService.getPaymentStats()));
    }
}
