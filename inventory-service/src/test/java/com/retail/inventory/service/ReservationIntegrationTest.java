package com.retail.inventory.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.server.ResponseStatusException;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Testcontainers
class ReservationIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired ReservationService reservations;
    @Autowired InventoryService inventory;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void setup() {
        jdbc.update("DELETE FROM inventory_reservation");
        jdbc.update("DELETE FROM inventory");
        inventory.initialize(1, 10);
    }

    @Test
    void retryDoesNotDeductOrReleaseTwice() {
        var id = UUID.randomUUID();
        assertEquals(reservations.reserve(id, 1, 3), reservations.reserve(id, 1, 3));
        assertEquals(7, inventory.get(1).quantity());
        assertTrue(reservations.release(id).released());
        assertTrue(reservations.release(id).released());
        assertTrue(reservations.reserve(id, 1, 3).released());
        assertEquals(10, inventory.get(1).quantity());
    }

    @Test
    void changedQuantityConflicts() {
        var id = UUID.randomUUID();
        reservations.reserve(id, 1, 3);
        var error = assertThrows(ResponseStatusException.class, () -> reservations.reserve(id, 1, 4));
        assertEquals(409, error.getStatusCode().value());
        assertEquals(7, inventory.get(1).quantity());
    }

    @Test
    void failedReservationCanBeRetried() {
        var id = UUID.randomUUID();
        assertThrows(ResponseStatusException.class, () -> reservations.reserve(id, 1, 11));
        assertEquals(10, inventory.get(1).quantity());
        assertEquals(2, reservations.reserve(id, 1, 2).quantity());
        assertEquals(8, inventory.get(1).quantity());
    }

    @Test
    void missingReservationReleaseDoesNotChangeStock() {
        var id = UUID.randomUUID();
        var error = assertThrows(ResponseStatusException.class, () -> reservations.release(id));
        assertEquals(404, error.getStatusCode().value());
        assertEquals(10, inventory.get(1).quantity());
        assertEquals(0, jdbc.queryForObject(
            "SELECT COUNT(*) FROM inventory_reservation", Integer.class));
    }

    @Test
    void competingReservationsCannotOversellStock() throws Exception {
        var firstId = UUID.randomUUID();
        var secondId = UUID.randomUUID();
        var start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> {
                start.await();
                return reserveStatus(firstId);
            });
            var second = executor.submit(() -> {
                start.await();
                return reserveStatus(secondId);
            });
            start.countDown();
            var statuses = List.of(
                first.get(20, TimeUnit.SECONDS), second.get(20, TimeUnit.SECONDS));
            assertTrue(statuses.contains(200));
            assertTrue(statuses.contains(409));
        }
        assertEquals(3, inventory.get(1).quantity());
        assertEquals(1, jdbc.queryForObject(
            "SELECT COUNT(*) FROM inventory_reservation", Integer.class));
    }

    private int reserveStatus(UUID id) {
        try {
            reservations.reserve(id, 1, 7);
            return 200;
        } catch (ResponseStatusException error) {
            return error.getStatusCode().value();
        }
    }

    @Test
    void concurrentRetriesDeductOnlyOnce() throws Exception {
        var id = UUID.randomUUID();
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> reservations.reserve(id, 1, 3));
            var second = executor.submit(() -> reservations.reserve(id, 1, 3));
            assertEquals(first.get(20, TimeUnit.SECONDS), second.get(20, TimeUnit.SECONDS));
        }
        assertEquals(7, inventory.get(1).quantity());
    }
    @Test
    void concurrentReleasesRestoreStockOnlyOnce() throws Exception {
        var id = UUID.randomUUID();
        reservations.reserve(id, 1, 3);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> {
                start.await();
                return reservations.release(id);
            });
            var second = executor.submit(() -> {
                start.await();
                return reservations.release(id);
            });
            start.countDown();
            var released = first.get(20, TimeUnit.SECONDS);
            assertTrue(released.released());
            assertEquals(released, second.get(20, TimeUnit.SECONDS));
        }
        assertEquals(10, inventory.get(1).quantity());
    }

    @Test
    void sameReservationIdCannotBeUsedForAnotherProduct() {
        inventory.initialize(2, 10);
        var id = UUID.randomUUID();
        reservations.reserve(id, 1, 3);
        var error = assertThrows(ResponseStatusException.class,
            () -> reservations.reserve(id, 2, 3));
        assertEquals(409, error.getStatusCode().value());
        assertEquals(7, inventory.get(1).quantity());
        assertEquals(10, inventory.get(2).quantity());
    }

}
