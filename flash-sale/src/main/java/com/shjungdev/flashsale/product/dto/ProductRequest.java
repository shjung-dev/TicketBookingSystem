package com.shjungdev.flashsale.product.dto;


import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductRequest {
    private String name;
    private BigDecimal price;
    private Integer stock;
    private String sku;
}
