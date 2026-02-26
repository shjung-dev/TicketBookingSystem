package com.shjungdev.flashsale.product.dto;


import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class ProductResponse {
    private UUID id;
    private String name;
    private BigDecimal price;
    private Integer availableStock;
    private String sku;
    private Instant createdAt;
    private Instant updatedAt;
}
