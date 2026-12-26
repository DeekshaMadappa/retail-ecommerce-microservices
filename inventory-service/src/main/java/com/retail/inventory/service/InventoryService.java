package com.retail.inventory.service;

import com.retail.inventory.dto.StockResponse;
import com.retail.inventory.repository.InventoryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InventoryService {
    private final InventoryRepository repository;

    public InventoryService(InventoryRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public StockResponse initialize(long id, int quantity) {
        if (id <= 0 || quantity < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid stock");
        }
        if (repository.initialize(id, quantity) == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Stock already exists");
        }
        return get(id);
    }

    public StockResponse get(long id) {
        return repository.findById(id)
            .map(stock -> new StockResponse(stock.getProductId(), stock.getQuantity()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Stock not found"));
    }

    @Transactional
    public StockResponse reserve(long id, int quantity) {
        if (quantity <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity must be positive");
        }
        // Check and subtract in one database statement to prevent overselling.
        if (repository.reserve(id, quantity) == 0) {
            if (!repository.existsById(id)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Stock not found");
            }
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Not enough stock");
        }
        return get(id);
    }
}
