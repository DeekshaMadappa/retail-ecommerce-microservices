package com.retail.product.service;

import com.retail.product.dto.ProductRequest;
import com.retail.product.entity.Product;
import com.retail.product.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProductServiceTest {
    private final ProductRepository repository = mock(ProductRepository.class);
    private final ProductService service = new ProductService(repository);

    @Test
    void createsProduct() {
        when(repository.save(any(Product.class))).thenAnswer(call -> call.getArgument(0));
        var result = service.create(new ProductRequest("A1", "Shirt", new BigDecimal("19.99")));
        assertEquals("A1", result.sku());
        assertEquals(new BigDecimal("19.99"), result.price());
    }

    @Test
    void missingProductReturns404() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        var exception = assertThrows(ResponseStatusException.class, () -> service.get(99));
        assertEquals(404, exception.getStatusCode().value());
    }

    @Test
    void cannotChangeSku() {
        when(repository.findById(1L)).thenReturn(Optional.of(new Product("A1", "Shirt", BigDecimal.TEN)));
        var exception = assertThrows(ResponseStatusException.class,
            () -> service.update(1, new ProductRequest("B1", "Shirt", BigDecimal.TEN)));
        assertEquals(400, exception.getStatusCode().value());
    }
}
