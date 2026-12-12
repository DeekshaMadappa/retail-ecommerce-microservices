package com.retail.inventory.service;

import com.retail.inventory.entity.Inventory;
import com.retail.inventory.repository.InventoryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InventoryServiceTest {
    private final InventoryRepository repository = mock(InventoryRepository.class);
    private final InventoryService service = new InventoryService(repository);

    @Test
    void reservesStock() {
        Inventory stock = mock(Inventory.class);
        when(stock.getProductId()).thenReturn(1L);
        when(stock.getQuantity()).thenReturn(8);
        when(repository.reserve(1L, 2)).thenReturn(1);
        when(repository.findById(1L)).thenReturn(Optional.of(stock));
        assertEquals(8, service.reserve(1, 2).quantity());
    }

    @Test
    void insufficientStockReturns409() {
        when(repository.existsById(1L)).thenReturn(true);
        var exception = assertThrows(ResponseStatusException.class, () -> service.reserve(1, 20));
        assertEquals(409, exception.getStatusCode().value());
    }

    @Test
    void missingStockReturns404() {
        var exception = assertThrows(ResponseStatusException.class, () -> service.reserve(1, 2));
        assertEquals(404, exception.getStatusCode().value());
    }

    @Test
    void rejectsNegativeQuantity() {
        var exception = assertThrows(ResponseStatusException.class, () -> service.reserve(1, -2));
        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(repository);
    }
}
