package com.flipkart.payment.service.impl;

import com.flipkart.common.dto.PagedResponse;
import com.flipkart.common.enums.PaymentStatus;
import com.flipkart.common.event.PaymentProcessedEvent;
import com.flipkart.common.exception.ResourceNotFoundException;
import com.flipkart.payment.config.MockPaymentConfig;
import com.flipkart.payment.dto.request.RefundRequest;
import com.flipkart.payment.dto.request.VerifyPaymentRequest;
import com.flipkart.payment.dto.response.CreatePaymentResponse;
import com.flipkart.payment.dto.response.PaymentResponse;
import com.flipkart.payment.entity.Payment;
import com.flipkart.payment.entity.PaymentMethod;
import com.flipkart.payment.entity.Refund;
import com.flipkart.payment.entity.RefundStatus;
import com.flipkart.payment.kafka.PaymentEventProducer;
import com.flipkart.payment.repository.PaymentRepository;
import com.flipkart.payment.repository.RefundRepository;
import com.flipkart.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final MockPaymentConfig mockPaymentConfig;
    private final PaymentEventProducer paymentEventProducer;

    @Override
    @Transactional
    public CreatePaymentResponse createPayment(String orderId, BigDecimal amount, String userId) {
        Payment payment = paymentRepository.findByOrderId(orderId).orElse(null);
        String mockGatewayOrderId = "MOCK_ORDER_" + UUID.randomUUID().toString().replace("-","").substring(0,16).toUpperCase();

        if (payment == null) {
            payment = Payment.builder()
                    .orderId(orderId).userId(userId).amount(amount)
                    .gatewayName("MOCK").gatewayOrderId(mockGatewayOrderId)
                    .status(PaymentStatus.INITIATED).build();
        } else {
            payment.setGatewayOrderId(mockGatewayOrderId);
            payment.setAmount(amount);
        }
        paymentRepository.save(payment);
        log.info("Mock payment created for orderId={} paymentId={}", orderId, payment.getId());

        CreatePaymentResponse response = new CreatePaymentResponse();
        response.setPaymentId(payment.getId());
        response.setGatewayOrderId(mockGatewayOrderId);
        response.setAmount(amount);
        response.setCurrency("INR");
        return response;
    }

    @Override
    @Transactional
    public PaymentResponse verifyAndCapturePayment(VerifyPaymentRequest request) {
        Payment payment = paymentRepository.findByOrderId(request.getOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found for orderId: " + request.getOrderId()));

        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            log.info("Payment for orderId={} already SUCCESS", request.getOrderId());
            return mapToResponse(payment);
        }

        boolean succeed = mockPaymentConfig.isAutoSucceed() ||
                (request.getGatewayPaymentId() != null && !request.getGatewayPaymentId().startsWith("FAIL_"));

        if (succeed) {
            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setGatewayPaymentId(request.getGatewayPaymentId() != null
                    ? request.getGatewayPaymentId()
                    : "MOCK_PAY_" + UUID.randomUUID().toString().replace("-","").substring(0,16).toUpperCase());
            payment.setGatewaySignature("MOCK_SIG_" + UUID.randomUUID().toString().replace("-","").toUpperCase());
            payment.setPaidAt(LocalDateTime.now());

            if (request.getPaymentMethod() != null && !request.getPaymentMethod().isBlank()) {
                try {
                    payment.setPaymentMethod(PaymentMethod.valueOf(request.getPaymentMethod().toUpperCase()));
                } catch (IllegalArgumentException e) {
                    payment.setPaymentMethod(PaymentMethod.UPI);
                }
            }
            paymentRepository.save(payment);
            publishPaymentEvent(payment, PaymentStatus.SUCCESS, null);
            log.info("Mock payment SUCCESS for orderId={}", request.getOrderId());
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason("Simulated failure (set gatewayPaymentId to anything not starting with FAIL_ to succeed)");
            payment.setFailedAt(LocalDateTime.now());
            paymentRepository.save(payment);
            publishPaymentEvent(payment, PaymentStatus.FAILED, payment.getFailureReason());
            log.info("Mock payment FAILED for orderId={}", request.getOrderId());
        }
        return mapToResponse(payment);
    }

    @Override
    public void processWebhook(String signature, String payload) {
        log.info("Webhook called in MOCK mode — no-op. Use POST /payments/verify instead.");
    }

    @Override
    public PaymentResponse getPaymentByOrderId(String orderId) {
        return mapToResponse(paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found for orderId: " + orderId)));
    }

    @Override
    public PaymentResponse getPaymentById(String paymentId) {
        return mapToResponse(paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + paymentId)));
    }

    @Override
    public PagedResponse<PaymentResponse> getUserPayments(String userId, Pageable pageable) {
        return buildPagedResponse(paymentRepository.findByUserId(userId, pageable));
    }

    @Override
    @Transactional
    public PaymentResponse initiateRefund(String paymentId, RefundRequest request) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + paymentId));

        if (payment.getStatus() != PaymentStatus.SUCCESS)
            throw new RuntimeException("Cannot refund a payment that is not in SUCCESS state");

        BigDecimal remaining = payment.getAmount().subtract(payment.getRefundedAmount());
        if (request.getAmount().compareTo(remaining) > 0)
            throw new RuntimeException("Refund amount exceeds remaining refundable: " + remaining);

        Refund refund = Refund.builder()
                .payment(payment).orderId(payment.getOrderId())
                .amount(request.getAmount()).reason(request.getReason())
                .gatewayRefundId("MOCK_REFUND_" + UUID.randomUUID().toString().replace("-","").substring(0,16).toUpperCase())
                .status(RefundStatus.SUCCESS).processedAt(LocalDateTime.now()).build();

        refundRepository.save(refund);
        payment.setRefundedAmount(payment.getRefundedAmount().add(request.getAmount()));
        paymentRepository.save(payment);
        log.info("Mock refund of {} processed for paymentId={}", request.getAmount(), paymentId);
        return mapToResponse(payment);
    }

    @Override
    public PagedResponse<PaymentResponse> getAllPayments(Pageable pageable) {
        return buildPagedResponse(paymentRepository.findAll(pageable));
    }

    @Override
    public PagedResponse<PaymentResponse> getPaymentsByStatus(PaymentStatus status, Pageable pageable) {
        return buildPagedResponse(paymentRepository.findByStatus(status, pageable));
    }

    @Override
    public Object getPaymentStats() {
        return Map.of(
                "successPayments",   paymentRepository.countByStatus(PaymentStatus.SUCCESS),
                "failedPayments",    paymentRepository.countByStatus(PaymentStatus.FAILED),
                "initiatedPayments", paymentRepository.countByStatus(PaymentStatus.INITIATED)
        );
    }

    private void publishPaymentEvent(Payment payment, PaymentStatus status, String failureReason) {
        paymentEventProducer.sendPaymentProcessedEvent(PaymentProcessedEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .orderId(payment.getOrderId()).paymentId(payment.getId())
                .userId(payment.getUserId()).userEmail(payment.getUserEmail())
                .amount(payment.getAmount()).currency(payment.getCurrency())
                .status(status.name()).failureReason(failureReason)
                .transactionId(payment.getGatewayPaymentId())
                .processedAt(LocalDateTime.now()).build());
    }

    private PaymentResponse mapToResponse(Payment payment) {
        PaymentResponse r = new PaymentResponse();
        r.setPaymentId(payment.getId()); r.setOrderId(payment.getOrderId());
        r.setAmount(payment.getAmount()); r.setCurrency(payment.getCurrency());
        r.setStatus(payment.getStatus()); r.setPaymentMethod(payment.getPaymentMethod());
        r.setGatewayPaymentId(payment.getGatewayPaymentId()); r.setCreatedAt(payment.getCreatedAt());
        return r;
    }

    private PagedResponse<PaymentResponse> buildPagedResponse(Page<Payment> page) {
        PagedResponse<PaymentResponse> r = new PagedResponse<>();
        r.setContent(page.getContent().stream().map(this::mapToResponse).collect(Collectors.toList()));
        r.setPageNumber(page.getNumber()); r.setPageSize(page.getSize());
        r.setTotalElements(page.getTotalElements()); r.setTotalPages(page.getTotalPages());
        r.setFirst(page.isFirst()); r.setLast(page.isLast());
        return r;
    }
}
