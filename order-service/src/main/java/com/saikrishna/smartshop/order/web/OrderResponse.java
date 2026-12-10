package com.saikrishna.smartshop.order.web;

import com.saikrishna.smartshop.order.domain.CustomerOrder;
import com.saikrishna.smartshop.order.domain.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(Long id, String userId, OrderStatus status, BigDecimal total, Instant createdAt,
                            List<Item> items) {

    public record Item(Long productId, String productName, BigDecimal unitPrice, int quantity) {
    }

    public static OrderResponse from(CustomerOrder o) {
        return new OrderResponse(o.getId(), o.getUserId(), o.getStatus(), o.getTotal(), o.getCreatedAt(),
                o.getItems().stream()
                        .map(i -> new Item(i.getProductId(), i.getProductName(), i.getUnitPrice(), i.getQuantity()))
                        .toList());
    }
}
