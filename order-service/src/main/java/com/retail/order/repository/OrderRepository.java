package com.retail.order.repository;

import com.retail.order.entity.CustomerOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<CustomerOrder, UUID> {
}
