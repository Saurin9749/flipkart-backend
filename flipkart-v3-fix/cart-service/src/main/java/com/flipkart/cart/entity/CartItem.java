package com.flipkart.cart.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;
import java.math.BigDecimal;

@Entity
@Table(name = "cart_items")
@Data @Builder @NoArgsConstructor @AllArgsConstructor @EqualsAndHashCode(of = "id")
public class CartItem {
    @Id @UuidGenerator
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cart_id")
    @ToString.Exclude
    private Cart cart;

    private String productId;
    private String productName;
    private String productImageUrl;
    private String brand;
    private String sellerId;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal mrp;
}
