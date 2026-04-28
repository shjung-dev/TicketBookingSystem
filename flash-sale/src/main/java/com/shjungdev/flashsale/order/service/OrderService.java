package com.shjungdev.flashsale.order.service;

import com.shjungdev.flashsale.User.repository.UserRepository;
import com.shjungdev.flashsale.common.exception.InSufficientStockException;
import com.shjungdev.flashsale.common.jwt.AuthUserDetails;
import com.shjungdev.flashsale.order.dto.OrderEvent;
import com.shjungdev.flashsale.order.dto.OrderRequest;
import com.shjungdev.flashsale.order.dto.OrderResponse;
import com.shjungdev.flashsale.order.model.Order;
import com.shjungdev.flashsale.order.model.OrderOutbox;
import com.shjungdev.flashsale.order.model.OrderOutboxStatus;
import com.shjungdev.flashsale.order.model.OrderStatus;
import com.shjungdev.flashsale.order.repository.OrderOutboxRepository;
import com.shjungdev.flashsale.order.repository.OrderRepository;
import com.shjungdev.flashsale.product.model.Product;
import com.shjungdev.flashsale.product.repository.ProductRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@RequiredArgsConstructor
@Service
public class OrderService {

        private final OrderRepository orderRepository;
        private final ProductRepository productRepository;
        private final UserRepository userRepository;
        private final RedisService redisService;
        private final OrderOutboxRepository orderOutboxRepository;
        private final ObjectMapper objectMapper;

        @Transactional
        public OrderResponse createOrder(
                        OrderRequest orderRequest,
                        @AuthenticationPrincipal AuthUserDetails userDetails) {

                UUID productId = orderRequest.getProductId();
                int quantity = orderRequest.getQuantity();
                String redisKey = "stock:product:" + productId;

                log.info("Creating order for user: {} , product: {} , qty: {}", userDetails.getUserId(), productId,
                                quantity);

                Long remaining = redisService.decrement(redisKey, quantity);

                if (remaining == null || remaining < 0) {
                        redisService.increment(redisKey, quantity);
                        log.info("Not enough stock available for product id: {}", productId);
                        throw new InSufficientStockException("There is not enough stock for product id: " + productId);
                }

                Product product = productRepository.findById(productId)
                                .orElseThrow(() -> new RuntimeException("Product not found: " + productId));

                try {
                        Order order = Order.builder()
                                        .user(userRepository.getReferenceById(userDetails.getUserId()))
                                        .product(product)
                                        .quantity(quantity)
                                        .status(OrderStatus.PENDING)
                                        .eventId(UUID.randomUUID())
                                        .priceAtOrder(product.getPrice())
                                        .build();

                        order = orderRepository.save(order);

                        OrderEvent orderEvent = OrderEvent.builder()
                                        .orderId(order.getId())
                                        .userId(userDetails.getUserId())
                                        .productId(productId)
                                        .quantity(quantity)
                                        .eventType("CREATE_ORDER")
                                        .eventId(order.getEventId())
                                        .build();

                        String payload = objectMapper.writeValueAsString(orderEvent);

                        OrderOutbox outbox = OrderOutbox.builder()
                                        .eventId(order.getEventId())
                                        .eventType("CREATE_ORDER")
                                        .payload(payload)
                                        .status(OrderOutboxStatus.PENDING)
                                        .retryCount(0)
                                        .build();

                        orderOutboxRepository.save(outbox);

                        return toResponse(order);
                } catch (JsonProcessingException e) {
                        redisService.increment(redisKey, quantity);
                        log.error("Failed to serialize order event for outbox: {}", e.getMessage());
                        throw new RuntimeException("Failed to process order", e);
                } catch (RuntimeException e) {
                        redisService.increment(redisKey, quantity);
                        log.error("Failed to create order, rolling back stock: {}", e.getMessage());
                        throw e;
                }
        }

        private OrderResponse toResponse(Order order) {
                return OrderResponse.builder()
                                .orderId(order.getId())
                                .productId(order.getProduct().getId())
                                .productName(order.getProduct().getName())
                                .userId(order.getUser().getUserId())
                                .userName(order.getUser().getName())
                                .quantity(order.getQuantity())
                                .priceAtOrder(order.getPriceAtOrder())
                                .status(order.getStatus())
                                .createdAt(order.getCreatedAt())
                                .updatedAt(order.getUpdatedAt())
                                .build();
        }
}
