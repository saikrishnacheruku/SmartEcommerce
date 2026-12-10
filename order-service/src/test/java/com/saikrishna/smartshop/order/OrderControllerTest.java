package com.saikrishna.smartshop.order;

import com.saikrishna.smartshop.order.client.ProductServiceUnavailableException;
import com.saikrishna.smartshop.order.domain.CustomerOrder;
import com.saikrishna.smartshop.order.domain.OrderItem;
import com.saikrishna.smartshop.order.web.OrderController;
import com.saikrishna.smartshop.order.web.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
class OrderControllerTest {

    @Autowired
    MockMvc mvc;
    @MockitoBean
    OrderService orders;

    private static final String VALID = "{\"userId\":\"sai\",\"items\":[{\"productId\":1,\"quantity\":2}]}";

    @Test
    void placesOrder() throws Exception {
        CustomerOrder order = new CustomerOrder("sai", List.of(new OrderItem(1L, "Smartphone", new BigDecimal("100"), 2)));
        ReflectionTestUtils.setField(order, "id", 5L);
        when(orders.place(any())).thenReturn(order);

        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.total").value(200))
                .andExpect(jsonPath("$.status").value("PLACED"));
    }

    @Test
    void validatesRequest() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"\",\"items\":[]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void productServiceDownGives503() throws Exception {
        when(orders.place(any())).thenThrow(new ProductServiceUnavailableException("down", null));
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isServiceUnavailable());
    }
}
