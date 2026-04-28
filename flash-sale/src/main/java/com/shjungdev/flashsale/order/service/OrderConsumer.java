package com.shjungdev.flashsale.order.service;

import com.shjungdev.flashsale.common.exception.ProductNotFoundException;
import com.shjungdev.flashsale.order.dto.OrderEvent;
import com.shjungdev.flashsale.order.model.Order;
import com.shjungdev.flashsale.order.model.OrderStatus;
import com.shjungdev.flashsale.order.repository.OrderRepository;
import com.shjungdev.flashsale.product.model.Product;
import com.shjungdev.flashsale.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderConsumer {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;

    @KafkaListener(topics = "order-events", groupId = "order-group")
    @Transactional
    public void consume(OrderEvent orderEvent) {
        log.info("Processing: {}", orderEvent);

        if (!"CREATE_ORDER".equals(orderEvent.getEventType())) {
            log.warn("Unsupported event type: {}", orderEvent.getEventType());
            return;
        }

        Order order = orderRepository.findById(orderEvent.getOrderId())
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderEvent.getOrderId()));

        if (order.getStatus() == OrderStatus.COMPLETED) {
            log.info("Order already completed, skipping duplicate event: {}", orderEvent.getEventId());
            return;
        }

        if (order.getStatus() != OrderStatus.PENDING) {
            log.warn("Order {} is in status {} and cannot be processed for event {}", order.getId(), order.getStatus(), orderEvent.getEventId());
            return;
        }

        Product product = productRepository.findById(orderEvent.getProductId())
                .orElseThrow(() -> new ProductNotFoundException("Product not found: " + orderEvent.getProductId()));

        // Deduct DB stock
        product.setAvailableStock(product.getAvailableStock() - orderEvent.getQuantity());

        order.setStatus(OrderStatus.COMPLETED);
        order.setProduct(product);

        productRepository.save(product);
        orderRepository.save(order);

        log.info("Order processed successfully: {}", orderEvent);
    }
}