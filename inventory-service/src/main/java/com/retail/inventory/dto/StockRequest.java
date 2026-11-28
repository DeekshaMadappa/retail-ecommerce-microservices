package com.retail.inventory.dto;

import jakarta.validation.constraints.*;

public record StockRequest(@NotNull @PositiveOrZero Integer quantity) {}
