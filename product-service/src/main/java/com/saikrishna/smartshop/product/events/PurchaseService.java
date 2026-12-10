package com.saikrishna.smartshop.product.events;

import com.saikrishna.smartshop.common.OrderPlacedEvent;
import com.saikrishna.smartshop.product.domain.ProcessedOrder;
import com.saikrishna.smartshop.product.domain.ProcessedOrderRepository;
import com.saikrishna.smartshop.product.domain.ProductRepository;
import com.saikrishna.smartshop.product.domain.UserPurchase;
import com.saikrishna.smartshop.product.domain.UserPurchaseRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Applies an order.placed event: reduce stock and remember the purchase for recommendations. */
@Service
public class PurchaseService {

    private static final Logger log = LoggerFactory.getLogger(PurchaseService.class);

    private final ProductRepository products;
    private final UserPurchaseRepository purchases;
    private final ProcessedOrderRepository processed;

    public PurchaseService(ProductRepository products, UserPurchaseRepository purchases,
                           ProcessedOrderRepository processed) {
        this.products = products;
        this.purchases = purchases;
        this.processed = processed;
    }

    @Transactional
    public void onOrderPlaced(OrderPlacedEvent event) {
        if (processed.existsById(event.orderId())) {
            log.info("Order {} already processed, skipping duplicate event", event.orderId());
            return;
        }
        for (OrderPlacedEvent.Item item : event.items()) {
            products.findById(item.productId()).ifPresent(p -> p.decreaseStock(item.quantity()));
            purchases.save(new UserPurchase(event.userId(), item.productId(), event.orderId()));
        }
        processed.save(new ProcessedOrder(event.orderId()));
        log.info("Order {}: stock updated for {} items", event.orderId(), event.items().size());
    }
}
