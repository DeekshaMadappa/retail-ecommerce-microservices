package com.retail.inventory.service;

import com.retail.inventory.repository.InventoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.server.ResponseStatusException;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Testcontainers
class InventoryConcurrencyTest {
    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    InventoryService service;

    @Autowired
    InventoryRepository repository;

    @BeforeEach
    void clearInventory() {
        repository.deleteAll();
    }

    @Test
    void concurrentReservationsCannotOversell() throws Exception {
        service.initialize(1, 10);
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        Callable<Integer> reserve = () -> {
            ready.countDown();
            if (!start.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Reservation did not start");
            }
            try {
                service.reserve(1, 7);
                return 200;
            } catch (ResponseStatusException exception) {
                return exception.getStatusCode().value();
            }
        };

        var executor = Executors.newFixedThreadPool(2);
        try {
            var first = executor.submit(reserve);
            var second = executor.submit(reserve);
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();
            int firstStatus = first.get(20, TimeUnit.SECONDS);
            int secondStatus = second.get(20, TimeUnit.SECONDS);
            assertTrue((firstStatus == 200 && secondStatus == 409)
                || (firstStatus == 409 && secondStatus == 200));
            assertEquals(3, service.get(1).quantity());
        } finally {
            start.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(20, TimeUnit.SECONDS));
        }
    }

    @Test
    void duplicateInitializationDoesNotReplaceStock() {
        service.initialize(1, 10);
        var exception = assertThrows(ResponseStatusException.class,
            () -> service.initialize(1, 20));
        assertEquals(409, exception.getStatusCode().value());
        assertEquals(10, service.get(1).quantity());
    }

    @Test
    void failedReservationLeavesStockUnchanged() {
        service.initialize(1, 3);
        var exception = assertThrows(ResponseStatusException.class,
            () -> service.reserve(1, 4));
        assertEquals(409, exception.getStatusCode().value());
        assertEquals(3, service.get(1).quantity());
    }
}
