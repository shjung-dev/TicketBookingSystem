package com.shjungdev.flashsale.order.repository;

import com.shjungdev.flashsale.order.model.OrderOutbox;
import com.shjungdev.flashsale.order.model.OrderOutboxStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.UUID;

public interface OrderOutboxRepository extends JpaRepository<OrderOutbox, UUID> {

    List<OrderOutbox> findByStatus(OrderOutboxStatus status);

    @Query("SELECT o FROM OrderOutbox o WHERE o.status = :status ORDER BY o.createdAt ASC")
    List<OrderOutbox> findPendingEvents(@Param("status") OrderOutboxStatus status);
}
