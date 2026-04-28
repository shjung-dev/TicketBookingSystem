package com.shjungdev.flashsale.order.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shjungdev.flashsale.order.dto.OrderEvent;
import com.shjungdev.flashsale.order.model.OrderOutbox;
import com.shjungdev.flashsale.order.model.OrderOutboxStatus;
import com.shjungdev.flashsale.order.model.OrderStatus;
import com.shjungdev.flashsale.order.repository.OrderOutboxRepository;
import com.shjungdev.flashsale.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderOutboxProcessor {

    private final OrderOutboxRepository orderOutboxRepository;
    private final OrderRepository orderRepository;
    private final RedisService redisService;
    private final KafkaTemplate<String, OrderEvent> kafkaTemplate;
    private final ObjectMapper objectMapper;

    private static final String ORDER_TOPIC = "order-events";
    private static final int MAX_RETRY_COUNT = 3;

    @Scheduled(fixedDelay = 5000)
    public void processOutboxEvents() {
        List<OrderOutbox> pendingEvents = orderOutboxRepository.findPendingEvents(OrderOutboxStatus.PENDING);

        for (OrderOutbox outbox : pendingEvents) {
            OrderEvent orderEvent = null;
            try {
                final OrderEvent event = objectMapper.readValue(outbox.getPayload(), OrderEvent.class); //Deserialize payload to OrderEvent
                orderEvent = event;

                kafkaTemplate.send(ORDER_TOPIC, event.getEventId().toString(), event)
                        .whenComplete((result, ex) -> {
                            if (ex != null) {
                                log.error("Failed to send order event to Kafka: {}", event, ex);
                                handleFailure(outbox, event);
                            } else {
                                log.info("Sent order event to Kafka: {}", event);
                                markAsSent(outbox);
                            }
                        });

            } catch (Exception e) {
                log.error("Failed to process outbox event {}: {}", outbox.getId(), e.getMessage());
                handleFailure(outbox, orderEvent);
            }
        }
    }

    private void markAsSent(OrderOutbox outbox) {
        if (!"SENT".equals(outbox.getStatus().name())) {
            outbox.setStatus(OrderOutboxStatus.SENT);
        }
        outbox.setProcessedAt(Instant.now());
        orderOutboxRepository.save(outbox);
    }

    private void handleFailure(OrderOutbox outbox, OrderEvent orderEvent) {
        outbox.setRetryCount(outbox.getRetryCount() + 1);
        if (outbox.getRetryCount() >= MAX_RETRY_COUNT) {
            outbox.setStatus(OrderOutboxStatus.FAILED);
            outbox.setProcessedAt(Instant.now());
            log.warn("Max retries reached for outbox event {}, marking as failed", outbox.getId());
            if (orderEvent != null) {
                cancelOrderAndRestoreStock(orderEvent);
            } else {
                log.warn("Cannot cancel order because the event payload could not be deserialized for outbox {}",
                        outbox.getId());
            }
        }
        orderOutboxRepository.save(outbox);
    }

    private void cancelOrderAndRestoreStock(OrderEvent orderEvent) {
        orderRepository.findById(orderEvent.getOrderId()).ifPresent(order -> {
            if (order.getStatus() == OrderStatus.PENDING) {
                order.setStatus(OrderStatus.CANCELLED);
                orderRepository.save(order);
                String key = "stock:product:" + orderEvent.getProductId();
                redisService.increment(key, orderEvent.getQuantity());
                log.info("Cancelled order {} and restored {} stock to {}", order.getId(), orderEvent.getQuantity(),
                        key);
            } else {
                log.info("Order {} was already {}, skipping cancellation.", order.getId(), order.getStatus());
            }
        });
    }
}