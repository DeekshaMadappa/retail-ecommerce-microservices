package com.retail.product.service;

import com.retail.product.dto.*;
import com.retail.product.entity.Product;
import com.retail.product.repository.ProductRepository;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProductService {
    private final ProductRepository repository;

    public ProductService(ProductRepository repository) {
        this.repository = repository;
    }

    public ProductResponse create(ProductRequest request) {
        return ProductResponse.from(repository.save(new Product(request.sku(), request.name(), request.price())));
    }

    public ProductResponse get(long id) {
        return ProductResponse.from(find(id));
    }

    public Page<ProductResponse> list(Pageable pageable) {
        return repository.findAll(pageable).map(ProductResponse::from);
    }

    @Transactional
    public ProductResponse update(long id, ProductRequest request) {
        Product product = find(id);
        if (!product.getSku().equals(request.sku())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "SKU cannot be changed");
        }
        product.update(request.name(), request.price());
        return ProductResponse.from(product);
    }

    private Product find(long id) {
        return repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }
}
