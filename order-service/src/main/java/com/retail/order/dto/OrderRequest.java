package com.retail.order.dto;

import jakarta.validation.constraints.Positive;

public record OrderRequest(@Positive long productId, @Positive int quantity) {}
