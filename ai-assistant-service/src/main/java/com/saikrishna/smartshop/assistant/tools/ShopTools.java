package com.saikrishna.smartshop.assistant.tools;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.List;

/**
 * Tools the LLM can call (function calling). Each one calls a real microservice, so answers about
 * products and orders come from live data, not from the model's imagination.
 */
@Component
public class ShopTools {

    private static final Logger log = LoggerFactory.getLogger(ShopTools.class);

    public record ProductSummary(Long id, String name, String brand, String category, BigDecimal price, int stock,
                                 double rating) {
    }

    public record OrderSummary(boolean found, Long orderId, String status, BigDecimal total, List<String> items,
                               String message) {
    }

    record SearchHitDto(ProductSummary product, double score) {
    }

    record OrderItemDto(String productName, int quantity) {
    }

    record OrderDto(Long id, String status, BigDecimal total, List<OrderItemDto> items) {
    }

    private final RestClient products;
    private final RestClient orders;

    public ShopTools(@Qualifier("loadBalancedRestClientBuilder") RestClient.Builder builder) {
        this.products = builder.clone().baseUrl("http://product-service").build();
        this.orders = builder.clone().baseUrl("http://order-service").build();
    }

    @Tool(description = "Search the SmartShop catalogue by meaning and keywords. "
            + "Use for any question about which products are available, their prices or stock.")
    public List<ProductSummary> searchProducts(
            @ToolParam(description = "What the customer is looking for, in their words") String query,
            @ToolParam(description = "Maximum price in INR, if the customer gave a budget", required = false)
            Double maxPrice) {
        log.info("Tool searchProducts(query={}, maxPrice={})", query, maxPrice);
        List<SearchHitDto> hits = products.get()
                .uri(b -> b.path("/api/products/search")
                        .queryParam("q", query)
                        .queryParamIfPresent("maxPrice", java.util.Optional.ofNullable(maxPrice))
                        .queryParam("limit", 5)
                        .build())
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });
        return hits == null ? List.of() : hits.stream().map(SearchHitDto::product).toList();
    }

    @Tool(description = "Find products similar to a given product id, for 'show me alternatives' questions.")
    public List<ProductSummary> similarProducts(@ToolParam(description = "Product id") Long productId) {
        log.info("Tool similarProducts(productId={})", productId);
        List<ProductSummary> similar = products.get()
                .uri("/api/products/{id}/similar?limit=4", productId)
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });
        return similar == null ? List.of() : similar;
    }

    @Tool(description = "Get the status, total and items of an order by its order number.")
    public OrderSummary getOrderStatus(@ToolParam(description = "The order number") Long orderId) {
        log.info("Tool getOrderStatus(orderId={})", orderId);
        try {
            OrderDto o = orders.get().uri("/api/orders/{id}", orderId).retrieve().body(OrderDto.class);
            if (o == null) {
                return notFound(orderId);
            }
            List<String> items = o.items() == null ? List.of()
                    : o.items().stream().map(i -> i.quantity() + " x " + i.productName()).toList();
            return new OrderSummary(true, o.id(), o.status(), o.total(), items, null);
        } catch (HttpClientErrorException.NotFound e) {
            return notFound(orderId);
        }
    }

    private static OrderSummary notFound(Long orderId) {
        return new OrderSummary(false, orderId, null, null, List.of(), "No order found with number " + orderId);
    }
}
