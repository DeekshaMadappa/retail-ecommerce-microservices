package com.retail.order.dto;

import com.retail.order.entity.CustomerOrder;
import com.retail.order.entity.OrderStatus;
import java.util.UUID;

public record OrderResponse(UUID id, long productId, int quantity, OrderStatus status) {
    public static OrderResponse from(CustomerOrder order) {
        return new OrderResponse(order.getId(), order.getProductId(),
            order.getQuantity(), order.getStatus());
    }
}
