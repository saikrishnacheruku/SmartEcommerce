package com.saikrishna.smartshop.order.client;

import com.saikrishna.smartshop.common.ProductView;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.Optional;

/**
 * Calls product-service through Eureka ("lb://product-service" resolved by the load-balanced RestClient)
 * inside a Resilience4j circuit breaker. If product-service is slow or down, the breaker opens and we fail
 * fast with 503 instead of piling up threads waiting on a dead service.
 */
@Component
public class HttpProductClient implements ProductClient {

    private final RestClient restClient;
    private final CircuitBreakerFactory<?, ?> circuitBreakers;

    public HttpProductClient(RestClient.Builder loadBalancedBuilder, CircuitBreakerFactory<?, ?> circuitBreakers) {
        this.restClient = loadBalancedBuilder.baseUrl("http://product-service").build();
        this.circuitBreakers = circuitBreakers;
    }

    @Override
    public Optional<ProductView> findProduct(Long productId) {
        return circuitBreakers.create("product-service").run(() -> {
            try {
                return Optional.ofNullable(restClient.get().uri("/api/products/{id}", productId)
                        .retrieve().body(ProductView.class));
            } catch (HttpClientErrorException e) {
                if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                    return Optional.empty(); // a missing product is an answer, not a failure
                }
                throw e;
            }
        }, error -> {
            throw new ProductServiceUnavailableException("Product service is unavailable, try again shortly", error);
        });
    }
}
