package com.saikrishna.smartshop.order.events;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.saikrishna.smartshop.common.OrderPlacedEvent;
import com.saikrishna.smartshop.common.Topics;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class KafkaOrderEventPublisher implements OrderEventPublisher {

    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper json;

    public KafkaOrderEventPublisher(KafkaTemplate<String, String> kafka, ObjectMapper json) {
        this.kafka = kafka;
        this.json = json;
    }

    /** Key = orderId, so all events of one order stay in order on one partition. */
    @Override
    public void orderPlaced(OrderPlacedEvent event) {
        try {
            kafka.send(Topics.ORDER_PLACED, String.valueOf(event.orderId()), json.writeValueAsString(event));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialize event", e);
        }
    }
}
