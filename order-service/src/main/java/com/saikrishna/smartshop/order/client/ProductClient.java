package com.saikrishna.smartshop.order.client;

import com.saikrishna.smartshop.common.ProductView;

import java.util.Optional;

/** Reads products from product-service. Interface, so the order logic can be tested without HTTP. */
public interface ProductClient {

    Optional<ProductView> findProduct(Long productId);
}
