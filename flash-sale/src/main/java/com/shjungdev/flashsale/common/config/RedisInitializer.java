package com.shjungdev.flashsale.common.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.shjungdev.flashsale.order.service.RedisService;
import com.shjungdev.flashsale.product.repository.ProductRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class RedisInitializer implements ApplicationRunner {
    private final ProductRepository productRepository;
    private final RedisService redisService;

    @Override
    public void run(ApplicationArguments args) {
        log.info("Initializing Redis stock data for products...");

        productRepository.findAllByDeletedAtIsNull().forEach(product -> {
            String redisKey = "stock:product:" + product.getId();
            int stock = product.getAvailableStock();
            redisService.set(redisKey, String.valueOf(stock));
            log.info("Set Redis key {} with stock {}", redisKey, stock);
        });

        log.info("Redis initialization complete.");
    }

}
