package com.shjungdev.flashsale.order.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderEvent {
    private UUID orderId;
    private UUID userId;
    private UUID eventId;
    private UUID productId;
    private Integer quantity;
    private String eventType; // CREATE_ORDER, CANCEL_ORDER, etc.
}