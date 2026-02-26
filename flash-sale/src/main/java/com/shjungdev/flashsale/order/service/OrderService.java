package com.shjungdev.flashsale.order.service;


import com.shjungdev.flashsale.User.model.User;
import com.shjungdev.flashsale.User.repository.UserRepository;
import com.shjungdev.flashsale.common.exception.InSufficientStockException;
import com.shjungdev.flashsale.common.exception.ProductNotFoundException;
import com.shjungdev.flashsale.common.jwt.AuthUserDetails;
import com.shjungdev.flashsale.order.dto.OrderRequest;
import com.shjungdev.flashsale.order.dto.OrderResponse;
import com.shjungdev.flashsale.order.model.Order;
import com.shjungdev.flashsale.order.model.OrderStatus;
import com.shjungdev.flashsale.order.repository.OrderRepository;
import com.shjungdev.flashsale.product.model.Product;
import com.shjungdev.flashsale.product.repository.ProductRepository;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;


    public OrderService(
            OrderRepository orderRepository,
            ProductRepository productRepository,
            UserRepository userRepository
            ){
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public OrderResponse createOrder(
            OrderRequest orderRequest,
            @AuthenticationPrincipal AuthUserDetails userDetails
    ){
        UUID productID = orderRequest.getProductId();
        Product product = productRepository.findById(productID)
                .orElseThrow(() -> new ProductNotFoundException(
                        "Product id:[" + productID + "] doesn't exist"
                ));

        if(product.getAvailableStock() < orderRequest.getQuantity()){
            throw new InSufficientStockException(
                    "There is not enough stock for product: " + product.getName()
            );
        }

        //Since user is jwt authenticated, we are very sure that user will exist
        //We avoid extra SELECT query since we just need the relationship mapping
        User user = userRepository.getReferenceById(userDetails.getUserId());

        product.setAvailableStock(
                product.getAvailableStock() - orderRequest.getQuantity()
        );

        Order order = Order.builder()
                .user(user)
                .product(product)
                .quantity(orderRequest.getQuantity())
                .priceAtOrder(product.getPrice())
                .status(OrderStatus.COMPLETED)
                .build();

        orderRepository.save(order);

        return toResponse(order);

    }


    private OrderResponse toResponse(Order order){
        return OrderResponse.builder()
                .orderId(order.getId())
                .productId(order.getProduct().getId())
                .productName(order.getProduct().getName())
                .quantity(order.getQuantity())
                .priceAtOrder(order.getPriceAtOrder())
                .status(order.getStatus())
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }
}
