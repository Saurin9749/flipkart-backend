package com.flipkart.inventory.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.LocalDateTime;

@Entity
@Table(name = "order_reservations", indexes = {
        @Index(name = "idx_ord_res_order", columnList = "orderId"),
        @Index(name = "idx_ord_res_product", columnList = "productId")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderReservation {

    @Id
    @UuidGenerator
    private String id;

    @Column(nullable = false)
    private String orderId;

    @Column(nullable = false)
    private String productId;

    @Column(nullable = false)
    private Integer quantity;

    @Builder.Default
    private Boolean released = false;

    @CreationTimestamp
    private LocalDateTime createdAt;
}
