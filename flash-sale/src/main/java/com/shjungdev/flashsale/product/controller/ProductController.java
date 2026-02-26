package com.shjungdev.flashsale.product.controller;


import com.shjungdev.flashsale.product.dto.ProductRequest;
import com.shjungdev.flashsale.product.dto.ProductResponse;
import com.shjungdev.flashsale.product.dto.UpdateProductRequest;
import com.shjungdev.flashsale.product.service.ProductService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/products")
public class ProductController {


    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @PreAuthorize("hasRole('ROOT') or hasRole('ADMIN')")
    @PostMapping
    public ProductResponse createProduct(@RequestBody ProductRequest productRequest){
        return productService.createProduct(productRequest);
    }

    @GetMapping
    public List<ProductResponse> getAllProducts(){
        return productService.getAllActiveProducts();
    }

    @GetMapping("/{id}")
    public ProductResponse getProduct(@PathVariable UUID id){
        return productService.getProductById(id);
    }

    @PreAuthorize("hasRole('ROOT') or hasRole('ADMIN')")
    @PutMapping("/{id}")
    public ProductResponse updateProduct(
            @PathVariable UUID id,
            @RequestBody UpdateProductRequest request
    ){
        return productService.updateProduct(id , request);
    }


    @PreAuthorize("hasRole('ROOT') or hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public void deleteProduct(@PathVariable UUID id){
        productService.softDeleteProduct(id);
    }

}
