package com.saikrishna.smartshop.product.web;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Size(max = 100) String brand,
        @NotBlank @Size(max = 100) String category,
        @NotBlank @Size(max = 2000) String description,
        @NotNull @DecimalMin("0.0") BigDecimal price,
        @Min(0) int stock,
        @Min(0) @Max(5) double rating) {
}
