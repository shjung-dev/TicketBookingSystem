package com.shjungdev.flashsale.order.repository;

import com.shjungdev.flashsale.order.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {
    boolean existsByEventId(UUID eventId);
}
