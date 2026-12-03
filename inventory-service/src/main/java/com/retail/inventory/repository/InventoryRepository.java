package com.retail.inventory.repository;

import com.retail.inventory.entity.Inventory;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {
    @Modifying
    @Query(value = "INSERT INTO inventory(product_id, quantity) VALUES (:id, :quantity) ON CONFLICT (product_id) DO NOTHING", nativeQuery = true)
    int initialize(@Param("id") long id, @Param("quantity") int quantity);

    @Modifying(clearAutomatically = true)
    @Query("UPDATE Inventory i SET i.quantity = i.quantity - :quantity WHERE i.productId = :id AND i.quantity >= :quantity")
    int reserve(@Param("id") long id, @Param("quantity") int quantity);
}
