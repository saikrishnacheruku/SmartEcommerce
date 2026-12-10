package com.saikrishna.smartshop.product.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

/** What a user bought, learned from order.placed events. Input for personalised recommendations. */
@Entity
@Table(name = "user_purchases", indexes = @Index(name = "idx_purchase_user", columnList = "userId, purchasedAt"))
public class UserPurchase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String userId;

    @Column(nullable = false)
    private Long productId;

    private Long orderId;

    private Instant purchasedAt = Instant.now();

    protected UserPurchase() {
    }

    public UserPurchase(String userId, Long productId, Long orderId) {
        this.userId = userId;
        this.productId = productId;
        this.orderId = orderId;
    }

    public String getUserId() {
        return userId;
    }

    public Long getProductId() {
        return productId;
    }

    public Long getOrderId() {
        return orderId;
    }
}
