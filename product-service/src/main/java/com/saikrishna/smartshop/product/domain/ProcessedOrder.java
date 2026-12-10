package com.saikrishna.smartshop.product.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Idempotent consumer: an order.placed event delivered twice must not reduce stock twice. */
@Entity
@Table(name = "processed_orders")
public class ProcessedOrder {

    @Id
    private Long orderId;

    private Instant processedAt = Instant.now();

    protected ProcessedOrder() {
    }

    public ProcessedOrder(Long orderId) {
        this.orderId = orderId;
    }

    public Long getOrderId() {
        return orderId;
    }
}
