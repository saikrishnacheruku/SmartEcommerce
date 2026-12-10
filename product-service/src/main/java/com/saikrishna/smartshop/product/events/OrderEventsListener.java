package com.saikrishna.smartshop.product.events;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.saikrishna.smartshop.common.OrderPlacedEvent;
import com.saikrishna.smartshop.common.Topics;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderEventsListener {

    private final PurchaseService purchaseService;
    private final ObjectMapper json;

    public OrderEventsListener(PurchaseService purchaseService, ObjectMapper json) {
        this.purchaseService = purchaseService;
        this.json = json;
    }

    @KafkaListener(topics = Topics.ORDER_PLACED, groupId = "product-service")
    public void onOrderPlaced(String message) throws Exception {
        purchaseService.onOrderPlaced(json.readValue(message, OrderPlacedEvent.class));
    }
}
