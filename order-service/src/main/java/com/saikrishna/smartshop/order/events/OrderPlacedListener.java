package com.saikrishna.smartshop.order.events;

import com.saikrishna.smartshop.common.OrderPlacedEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Publishes to Kafka only AFTER the order is committed to the database. If the transaction rolls back,
 * nothing is sent, so other services never hear about an order that does not exist.
 * (OrderFlow, my other project, uses the stronger Transactional Outbox pattern for the crash case.)
 */
@Component
public class OrderPlacedListener {

    private final OrderEventPublisher publisher;

    public OrderPlacedListener(OrderEventPublisher publisher) {
        this.publisher = publisher;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void afterCommit(OrderPlacedEvent event) {
        publisher.orderPlaced(event);
    }
}
