package com.saikrishna.smartshop.common;

import java.util.List;

/**
 * Published by order-service on topic {@link Topics#ORDER_PLACED}.
 * product-service uses it to reduce stock and to learn what each user bought (for recommendations).
 */
public record OrderPlacedEvent(String eventId, Long orderId, String userId, List<Item> items) {

    public record Item(Long productId, int quantity) {
    }
}
