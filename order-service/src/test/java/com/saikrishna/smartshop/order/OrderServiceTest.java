package com.saikrishna.smartshop.order;

import com.saikrishna.smartshop.common.OrderPlacedEvent;
import com.saikrishna.smartshop.common.ProductView;
import com.saikrishna.smartshop.order.client.ProductClient;
import com.saikrishna.smartshop.order.domain.CustomerOrder;
import com.saikrishna.smartshop.order.domain.OrderRepository;
import com.saikrishna.smartshop.order.web.OrderException;
import com.saikrishna.smartshop.order.web.OrderRequest;
import com.saikrishna.smartshop.order.web.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderServiceTest {

    private final OrderRepository orders = mock(OrderRepository.class);
    private final ProductClient products = mock(ProductClient.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final OrderService service = new OrderService(orders, products, events);

    private final ProductView phone = new ProductView(1L, "Smartphone", "Brand", "Electronics", "d",
            new BigDecimal("20000.00"), 5, 4.5);
    private final ProductView earbuds = new ProductView(2L, "Earbuds", "Brand", "Audio", "d",
            new BigDecimal("1299.00"), 100, 4.0);

    @BeforeEach
    void setUp() {
        when(products.findProduct(1L)).thenReturn(Optional.of(phone));
        when(products.findProduct(2L)).thenReturn(Optional.of(earbuds));
        when(orders.save(any(CustomerOrder.class))).thenAnswer(inv -> {
            CustomerOrder o = inv.getArgument(0);
            ReflectionTestUtils.setField(o, "id", 42L);
            return o;
        });
    }

    @Test
    void placesOrderWithServerSidePricesAndPublishesEvent() {
        CustomerOrder order = service.place(new OrderRequest("sai",
                List.of(new OrderRequest.Line(1L, 1), new OrderRequest.Line(2L, 2))));

        assertThat(order.getTotal()).isEqualByComparingTo("22598.00");
        ArgumentCaptor<OrderPlacedEvent> captor = ArgumentCaptor.forClass(OrderPlacedEvent.class);
        verify(events).publishEvent(captor.capture());
        assertThat(captor.getValue().orderId()).isEqualTo(42L);
        assertThat(captor.getValue().items()).hasSize(2);
    }

    @Test
    void rejectsWhenNotEnoughStock() {
        assertThatThrownBy(() -> service.place(new OrderRequest("sai", List.of(new OrderRequest.Line(1L, 6)))))
                .isInstanceOf(OrderException.class)
                .extracting(e -> ((OrderException) e).getStatus()).isEqualTo(HttpStatus.CONFLICT);
        verify(orders, never()).save(any());
        verify(events, never()).publishEvent(any(Object.class));
    }

    @Test
    void rejectsUnknownProduct() {
        when(products.findProduct(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.place(new OrderRequest("sai", List.of(new OrderRequest.Line(9L, 1)))))
                .isInstanceOf(OrderException.class)
                .extracting(e -> ((OrderException) e).getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
