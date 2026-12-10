package com.saikrishna.smartshop.order.web;

import com.saikrishna.smartshop.common.OrderPlacedEvent;
import com.saikrishna.smartshop.common.ProductView;
import com.saikrishna.smartshop.order.client.ProductClient;
import com.saikrishna.smartshop.order.domain.CustomerOrder;
import com.saikrishna.smartshop.order.domain.OrderItem;
import com.saikrishna.smartshop.order.domain.OrderRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class OrderService {

    private final OrderRepository orders;
    private final ProductClient productClient;
    private final ApplicationEventPublisher events;

    public OrderService(OrderRepository orders, ProductClient productClient, ApplicationEventPublisher events) {
        this.orders = orders;
        this.productClient = productClient;
        this.events = events;
    }

    /**
     * Validates every line against product-service (exists, enough stock), uses the server-side price
     * (never trust a price from the client), saves the order and announces it on Kafka after commit.
     */
    @Transactional
    public CustomerOrder place(OrderRequest request) {
        List<OrderItem> items = new ArrayList<>();
        for (OrderRequest.Line line : request.items()) {
            ProductView product = productClient.findProduct(line.productId())
                    .orElseThrow(() -> new OrderException(HttpStatus.NOT_FOUND,
                            "Product " + line.productId() + " not found"));
            if (product.stock() < line.quantity()) {
                throw new OrderException(HttpStatus.CONFLICT,
                        "Only " + product.stock() + " left of " + product.name());
            }
            items.add(new OrderItem(product.id(), product.name(), product.price(), line.quantity()));
        }
        CustomerOrder order = orders.save(new CustomerOrder(request.userId(), items));
        events.publishEvent(new OrderPlacedEvent(UUID.randomUUID().toString(), order.getId(), order.getUserId(),
                items.stream().map(i -> new OrderPlacedEvent.Item(i.getProductId(), i.getQuantity())).toList()));
        return order;
    }

    @Transactional(readOnly = true)
    public CustomerOrder get(Long id) {
        return orders.findById(id).orElseThrow(() -> new OrderException(HttpStatus.NOT_FOUND, "Order " + id + " not found"));
    }

    @Transactional(readOnly = true)
    public List<CustomerOrder> forUser(String userId) {
        return orders.findByUserIdOrderByCreatedAtDesc(userId);
    }
}
