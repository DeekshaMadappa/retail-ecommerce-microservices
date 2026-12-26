package com.retail.order.service;

import com.retail.order.dto.OrderRequest;
import com.retail.order.entity.CustomerOrder;
import com.retail.order.entity.OrderStatus;
import com.retail.order.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderServiceTest {
    private final OrderRepository repository = mock(OrderRepository.class);
    private final OrderService service = new OrderService(repository);

    @Test
    void savesPendingOrder() {
        when(repository.save(any(CustomerOrder.class))).thenAnswer(call -> call.getArgument(0));
        var result = service.create(new OrderRequest(42, 3));
        assertNotNull(result.id());
        assertEquals(42L, result.productId());
        assertEquals(3, result.quantity());
        assertEquals(OrderStatus.PENDING, result.status());
        verify(repository).save(any(CustomerOrder.class));
    }

    @Test
    void readsExistingOrder() {
        var id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.of(new CustomerOrder(id, 42, 3)));
        assertEquals(id, service.get(id).id());
    }

    @Test
    void missingOrderReturns404() {
        var id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());
        var error = assertThrows(ResponseStatusException.class, () -> service.get(id));
        assertEquals(404, error.getStatusCode().value());
    }
}
