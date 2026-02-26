package com.shjungdev.flashsale.order.controller;


import com.shjungdev.flashsale.common.jwt.AuthUserDetails;
import com.shjungdev.flashsale.order.dto.OrderRequest;
import com.shjungdev.flashsale.order.dto.OrderResponse;
import com.shjungdev.flashsale.order.service.OrderService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService){
        this.orderService = orderService;
    }


    @PreAuthorize("hasRole('USER')") //Allow only users to place an order
    @PostMapping
    public OrderResponse createOrder(
            @RequestBody OrderRequest orderRequest,
            @AuthenticationPrincipal AuthUserDetails userDetails
            ){
        return orderService.createOrder(orderRequest , userDetails);
    }

}
