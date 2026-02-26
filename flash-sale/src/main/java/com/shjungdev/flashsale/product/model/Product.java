package com.shjungdev.flashsale.product.model;


import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "products")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "product_id" , updatable = false , nullable = false)
    private UUID id;

    @Column(name = "product_name" , nullable = false , length = 150)
    private String name;

    @Column(name = "product_price" , nullable = false , precision = 12 , scale = 2)
    private BigDecimal price;

    @Column(name = "available_stock" , nullable = false)
    private Integer availableStock = 0;

    /**
     * Optimistic Locking Field
     * Prevents overselling under high concurrency
     */
    @Version
    @Column(name = "version" , nullable = false)
    private Long version;

    @Column(name = "created_at" , nullable = false , updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "sku")
    private String sku;

    @PrePersist
    protected void onCreate(){
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate(){
        this.updatedAt = Instant.now();
    }


    public void softDelete(){
        this.deletedAt = Instant.now();
    }

}
