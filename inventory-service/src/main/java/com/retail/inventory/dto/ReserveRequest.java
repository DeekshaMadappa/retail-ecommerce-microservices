package com.retail.inventory.dto;

import jakarta.validation.constraints.*;

public record ReserveRequest(@NotNull @Positive Integer quantity) {}
