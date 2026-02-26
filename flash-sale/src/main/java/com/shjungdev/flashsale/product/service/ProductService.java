package com.shjungdev.flashsale.product.service;


import com.shjungdev.flashsale.common.exception.DuplicateSkuException;
import com.shjungdev.flashsale.common.exception.ProductNotFoundException;
import com.shjungdev.flashsale.product.dto.ProductRequest;
import com.shjungdev.flashsale.product.dto.ProductResponse;
import com.shjungdev.flashsale.product.dto.UpdateProductRequest;
import com.shjungdev.flashsale.product.model.Product;
import com.shjungdev.flashsale.product.repository.ProductRepository;
import org.hibernate.sql.Update;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class ProductService {

    private final ProductRepository productRepository;


    public ProductService(
            ProductRepository productRepository
    ){
        this.productRepository = productRepository;
    }

    @Transactional
    public ProductResponse createProduct(ProductRequest request){

        String normalizedSku = request.getSku().replaceAll("\\s+","").toUpperCase();

        productRepository.findBySku(normalizedSku)
                .ifPresent(p -> {
                    throw new DuplicateSkuException(normalizedSku + " already exists");
                });

        Product product = new Product();
        product.setName(request.getName());
        product.setSku(normalizedSku);
        product.setPrice(request.getPrice());
        product.setAvailableStock(request.getStock());

        productRepository.save(product);

        return toResponse(product);
    }

    public List<ProductResponse> getAllActiveProducts(){
        List<Product> productList = productRepository.findAllByDeletedAtIsNull();

        return productList.stream()
                .map(this::toResponse)
                .toList();
    }

    private ProductResponse toResponse(Product product){
        return ProductResponse.builder()
                .id(product.getId())
                .name(product.getName())
                .sku(product.getSku())
                .price(product.getPrice())
                .availableStock(product.getAvailableStock())
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .build();
    }

    public ProductResponse getProductById(UUID id){
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(
                        "Product id:[" + id + "] doesn't exist"
                ));

        return toResponse(product);
    }

    @Transactional
    public ProductResponse updateProduct(UUID id , UpdateProductRequest request){
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(
                        "Product id:[" + id + "] doesn't exist"
                ));

        if(request.getName() != null){
            product.setName(request.getName());
        }

        if(request.getPrice() != null){
            product.setPrice(request.getPrice());
        }

        if(request.getStock() != null){
            product.setAvailableStock(request.getStock());
        }

        return toResponse(product);
    }

    @Transactional
    public void softDeleteProduct(UUID id){
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(
                        "Product id:[" + id + "] doesn't exist"
                ));

        product.softDelete();
    }
}
