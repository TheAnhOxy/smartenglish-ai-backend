package com.englishsmart.notification.cache;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class RedisCacheService {

    private final RedisTemplate<String, Object> redisTemplate;

    public void set(String key, Object value, Duration ttl) {
        try {
            redisTemplate.opsForValue().set(key, value, ttl);
        } catch (Exception e) {
            log.debug("Redis không khả dụng khi set key '{}': {}. Bỏ qua cache.", key, e.getMessage());
        }
    }

    public <T> Optional<T> get(String key, Class<T> targetClass) {
        try {
            Object val = redisTemplate.opsForValue().get(key);
            if (val != null) {
                if (targetClass.isInstance(val)) {
                    return Optional.of(targetClass.cast(val));
                }
                if (val instanceof Number && targetClass.equals(Long.class)) {
                    return Optional.of(targetClass.cast(((Number) val).longValue()));
                }
            }
        } catch (Exception e) {
            log.debug("Redis không khả dụng khi get key '{}': {}. Fallback database.", key, e.getMessage());
        }
        return Optional.empty();
    }

    public void delete(String key) {
        try {
            redisTemplate.delete(key);
        } catch (Exception e) {
            log.debug("Redis không khả dụng khi delete key '{}': {}.", key, e.getMessage());
        }
    }
}
