package com.saikrishna.smartshop.order.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record OrderRequest(@NotBlank String userId, @NotEmpty @Valid List<Line> items) {

    public record Line(@NotNull Long productId, @Min(1) @Max(10) int quantity) {
    }
}
