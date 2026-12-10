package com.saikrishna.smartshop.order.events;

import com.saikrishna.smartshop.common.OrderPlacedEvent;

public interface OrderEventPublisher {

    void orderPlaced(OrderPlacedEvent event);
}
