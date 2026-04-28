package com.shjungdev.flashsale.order.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class RedisService {

    private final StringRedisTemplate redisTemplate;

    
    public void set(String key, String value) {
        redisTemplate.opsForValue().set(key, value);
    }

    public void set(String key, String value, Duration ttl) {
        redisTemplate.opsForValue().set(key, value, ttl);
    }

    public String get(String key) {
        return redisTemplate.opsForValue().get(key);
    }

    public void delete(String key) {
        redisTemplate.delete(key);
    }

    public boolean exists(String key) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    public Long decrement(String key, long value) {
        return redisTemplate.opsForValue().decrement(key, value);
    }

    public Long increment(String key, long value) {
        return redisTemplate.opsForValue().increment(key, value);
    }

    public Long getAsLong(String key) {
        String val = redisTemplate.opsForValue().get(key);
        return val == null ? null : Long.parseLong(val);
    }
}