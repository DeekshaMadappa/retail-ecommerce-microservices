package com.retail.inventory.controller;

import com.retail.inventory.dto.*;
import com.retail.inventory.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {
    private final InventoryService service;

    public InventoryController(InventoryService service) {
        this.service = service;
    }

    @PostMapping("/{productId}")
    @ResponseStatus(HttpStatus.CREATED)
    public StockResponse initialize(@PathVariable long productId, @Valid @RequestBody StockRequest request) {
        return service.initialize(productId, request.quantity());
    }

    @GetMapping("/{productId}")
    public StockResponse get(@PathVariable long productId) {
        return service.get(productId);
    }

    @PostMapping("/{productId}/reserve")
    public StockResponse reserve(@PathVariable long productId, @Valid @RequestBody ReserveRequest request) {
        return service.reserve(productId, request.quantity());
    }
}
