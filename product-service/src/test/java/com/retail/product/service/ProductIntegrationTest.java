package com.retail.product.service;

import com.retail.product.dto.ProductRequest;
import com.retail.product.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.server.ResponseStatusException;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Testcontainers
class ProductIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired ProductService service;
    @Autowired ProductRepository repository;

    @BeforeEach
    void setup() {
        repository.deleteAll();
    }

    @Test
    void createsAndReadsProduct() {
        var created = service.create(request("A1", "Shirt", "19.99"));
        assertNotNull(created.id());
        assertEquals(created, service.get(created.id()));
    }

    @Test
    void duplicateSkuIsRejectedByDatabase() {
        service.create(request("A1", "Shirt", "19.99"));
        assertThrows(DataIntegrityViolationException.class,
            () -> service.create(request("A1", "Other shirt", "25.00")));
        assertEquals(1, repository.count());
    }

    @Test
    void updatePersistsAfterTransactionCompletes() {
        var created = service.create(request("A1", "Shirt", "19.99"));
        service.update(created.id(), request("A1", "Cotton shirt", "24.99"));
        var updated = service.get(created.id());
        assertEquals("Cotton shirt", updated.name());
        assertEquals(new BigDecimal("24.99"), updated.price());
    }

    @Test
    void changingSkuLeavesProductUnchanged() {
        var created = service.create(request("A1", "Shirt", "19.99"));
        var error = assertThrows(ResponseStatusException.class,
            () -> service.update(created.id(), request("B1", "Other shirt", "25.00")));
        assertEquals(400, error.getStatusCode().value());
        assertEquals(created, service.get(created.id()));
    }

    @Test
    void listsProductsInPages() {
        service.create(request("B1", "Shirt", "19.99"));
        service.create(request("A1", "Shoes", "29.99"));
        var page = service.list(PageRequest.of(0, 1, Sort.by("sku")));
        assertEquals(2, page.getTotalElements());
        assertEquals(1, page.getNumberOfElements());
        assertEquals("A1", page.getContent().getFirst().sku());
        assertTrue(page.hasNext());
    }

    private ProductRequest request(String sku, String name, String price) {
        return new ProductRequest(sku, name, new BigDecimal(price));
    }
}
