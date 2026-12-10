package com.saikrishna.smartshop.product;

import com.saikrishna.smartshop.common.OrderPlacedEvent;
import com.saikrishna.smartshop.product.domain.ProcessedOrderRepository;
import com.saikrishna.smartshop.product.domain.Product;
import com.saikrishna.smartshop.product.domain.ProductRepository;
import com.saikrishna.smartshop.product.domain.UserPurchase;
import com.saikrishna.smartshop.product.domain.UserPurchaseRepository;
import com.saikrishna.smartshop.product.events.PurchaseService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static com.saikrishna.smartshop.product.TestProducts.product;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PurchaseServiceTest {

    private final ProductRepository products = mock(ProductRepository.class);
    private final UserPurchaseRepository purchases = mock(UserPurchaseRepository.class);
    private final ProcessedOrderRepository processed = mock(ProcessedOrderRepository.class);
    private final PurchaseService service = new PurchaseService(products, purchases, processed);

    private final OrderPlacedEvent event = new OrderPlacedEvent("e1", 7L, "sai",
            List.of(new OrderPlacedEvent.Item(1L, 3)));

    @Test
    void reducesStockAndRecordsPurchase() {
        Product phone = product(1, "Smartphone", "Electronics", 20000); // stock 10
        when(products.findById(1L)).thenReturn(Optional.of(phone));
        when(processed.existsById(7L)).thenReturn(false);

        service.onOrderPlaced(event);

        assertThat(phone.getStock()).isEqualTo(7);
        verify(purchases, times(1)).save(any(UserPurchase.class));
        verify(processed).save(any());
    }

    @Test
    void duplicateEventIsIgnored() {
        when(processed.existsById(7L)).thenReturn(true);

        service.onOrderPlaced(event);

        verify(products, never()).findById(any());
        verify(purchases, never()).save(any());
    }
}
