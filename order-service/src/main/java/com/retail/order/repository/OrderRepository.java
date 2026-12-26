package com.retail.order.repository;

import com.retail.order.entity.CustomerOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<CustomerOrder, UUID> {
    @Modifying
    @Transactional
    @Query(value = "INSERT INTO customer_order (id, product_id, quantity, status) "
        + "VALUES (:id, :productId, :quantity, 'PENDING') ON CONFLICT (id) DO NOTHING", nativeQuery = true)
    int insertPendingIfAbsent(@Param("id") UUID id, @Param("productId") long productId,
                              @Param("quantity") int quantity);
}
