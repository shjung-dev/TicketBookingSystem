package com.shjungdev.flashsale.order.dto;

import com.shjungdev.flashsale.order.model.OrderStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class OrderResponse {
    private UUID orderId;

    private UUID productId;

    private String productName;

    private UUID userId;

    private String userName;

    private Integer quantity;

    private BigDecimal priceAtOrder;

    private OrderStatus status;

    private Instant createdAt;

    private Instant updatedAt;
}
