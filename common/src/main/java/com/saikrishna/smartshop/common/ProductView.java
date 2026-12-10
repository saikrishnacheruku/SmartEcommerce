package com.saikrishna.smartshop.common;

import java.math.BigDecimal;

/** Product data shared between services (product-service API response, read by order and assistant services). */
public record ProductView(Long id, String name, String brand, String category, String description,
                          BigDecimal price, int stock, double rating) {
}
