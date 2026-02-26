package com.shjungdev.flashsale.product.dto;


import lombok.Data;

import java.math.BigDecimal;

@Data
public class UpdateProductRequest {
    private String name;
    private BigDecimal price;
    private Integer stock;
}
