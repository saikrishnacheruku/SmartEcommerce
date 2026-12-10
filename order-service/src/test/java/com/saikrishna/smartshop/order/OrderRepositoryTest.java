package com.saikrishna.smartshop.order;

import com.saikrishna.smartshop.order.domain.CustomerOrder;
import com.saikrishna.smartshop.order.domain.OrderItem;
import com.saikrishna.smartshop.order.domain.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class OrderRepositoryTest {

    @Autowired
    OrderRepository orders;

    @Test
    void savesOrderWithItemsAndFindsByUser() {
        orders.save(new CustomerOrder("sai", List.of(
                new OrderItem(1L, "Phone", new BigDecimal("20000.00"), 1),
                new OrderItem(2L, "Earbuds", new BigDecimal("1299.00"), 2))));
        orders.save(new CustomerOrder("ravi", List.of(new OrderItem(3L, "Book", new BigDecimal("699.00"), 1))));

        List<CustomerOrder> mine = orders.findByUserIdOrderByCreatedAtDesc("sai");

        assertThat(mine).hasSize(1);
        assertThat(mine.get(0).getItems()).hasSize(2);
        assertThat(mine.get(0).getTotal()).isEqualByComparingTo("22598.00");
    }
}
