package com.retail.inventory.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "inventory")
public class Inventory {
    @Id
    private Long productId;
    @Column(nullable = false)
    private int quantity;

    protected Inventory() {}
    public Long getProductId() { return productId; }
    public int getQuantity() { return quantity; }
}
