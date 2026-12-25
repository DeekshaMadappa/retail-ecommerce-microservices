package com.retail.order.repository;

import com.retail.order.entity.CustomerOrder;
import com.retail.order.entity.OrderStatus;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class OrderRepositoryTest {
    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired OrderRepository orders;
    @Autowired EntityManager entityManager;
    @Autowired JdbcTemplate jdbc;

    @Test
    void persistsPendingOrder() {
        UUID id = UUID.randomUUID();
        orders.saveAndFlush(new CustomerOrder(id, 42, 3));
        entityManager.clear();

        CustomerOrder saved = orders.findById(id).orElseThrow();
        assertEquals(42L, saved.getProductId());
        assertEquals(3, saved.getQuantity());
        assertEquals(OrderStatus.PENDING, saved.getStatus());
    }

    @Test
    void duplicateOrderIdDoesNotReplaceExistingOrder() {
        UUID id = UUID.randomUUID();
        String insert = "INSERT INTO customer_order (id, product_id, quantity, status) "
            + "VALUES (?, ?, ?, ?) ON CONFLICT (id) DO NOTHING";

        assertEquals(1, jdbc.update(insert, id, 42L, 3, "PENDING"));
        assertEquals(0, jdbc.update(insert, id, 99L, 8, "PENDING"));

        CustomerOrder saved = orders.findById(id).orElseThrow();
        assertEquals(42L, saved.getProductId());
        assertEquals(3, saved.getQuantity());
        assertEquals(OrderStatus.PENDING, saved.getStatus());
    }

    @Test
    void duplicateInsertPreservesCancelledOrder() {
        UUID id = UUID.randomUUID();
        String insert = "INSERT INTO customer_order (id, product_id, quantity, status) "
            + "VALUES (?, ?, ?, ?) ON CONFLICT (id) DO NOTHING";

        assertEquals(1, jdbc.update(insert, id, 42L, 3, "CANCELLED"));
        assertEquals(0, jdbc.update(insert, id, 42L, 3, "PENDING"));

        CustomerOrder saved = orders.findById(id).orElseThrow();
        assertEquals(OrderStatus.CANCELLED, saved.getStatus());
        assertEquals(42L, saved.getProductId());
        assertEquals(3, saved.getQuantity());
    }

    @Test
    void databaseRejectsInvalidQuantity() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbc.update("INSERT INTO customer_order (id, product_id, quantity, status) VALUES (?, ?, ?, ?)",
                UUID.randomUUID(), 42L, 0, "PENDING"));
    }

    @Test
    void databaseRejectsUnknownStatus() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbc.update("INSERT INTO customer_order (id, product_id, quantity, status) VALUES (?, ?, ?, ?)",
                UUID.randomUUID(), 42L, 3, "UNKNOWN"));
    }

    @Test
    void databaseRejectsInvalidProductId() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbc.update("INSERT INTO customer_order (id, product_id, quantity, status) VALUES (?, ?, ?, ?)",
                UUID.randomUUID(), 0L, 3, "PENDING"));
    }

    @Test
    void rejectsInvalidQuantity() {
        assertThrows(IllegalArgumentException.class,
            () -> new CustomerOrder(UUID.randomUUID(), 42, 0));
    }
}
