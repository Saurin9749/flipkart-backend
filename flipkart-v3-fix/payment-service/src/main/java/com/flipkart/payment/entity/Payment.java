package com.flipkart.payment.entity;

import com.flipkart.common.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "payments", indexes = {
        @Index(name = "idx_payment_order", columnList = "orderId"),
        @Index(name = "idx_payment_user", columnList = "userId"),
        @Index(name = "idx_payment_gateway_txn", columnList = "gatewayTransactionId")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
public class Payment {

    @Id
    @UuidGenerator
    private String id;

    @Column(nullable = false)
    private String orderId;

    @Column(nullable = false)
    private String userId;

    private String userEmail;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    @Builder.Default
    private String currency = "INR";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private PaymentStatus status = PaymentStatus.INITIATED;

    @Enumerated(EnumType.STRING)
    private PaymentMethod paymentMethod;

    private String gatewayName;
    private String gatewayOrderId;
    private String gatewayTransactionId;
    private String gatewayPaymentId;
    private String gatewaySignature;
    private String gatewayResponse;

    private String bankName;
    private String upiId;
    private String cardLast4;
    private String cardNetwork;

    private String failureReason;
    private String failureCode;

    @Builder.Default
    @OneToMany(mappedBy = "payment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Refund> refunds = new ArrayList<>();

    @Builder.Default
    private BigDecimal refundedAmount = BigDecimal.ZERO;

    private LocalDateTime paidAt;
    private LocalDateTime failedAt;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
