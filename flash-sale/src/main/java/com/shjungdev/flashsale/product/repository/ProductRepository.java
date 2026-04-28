package com.shjungdev.flashsale.product.repository;

import com.shjungdev.flashsale.product.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductRepository extends JpaRepository<Product, UUID> {

    Optional<Product> findBySkuAndDeletedAtIsNull(String sku);

    List<Product> findAllByDeletedAtIsNull(); // Active products
}
