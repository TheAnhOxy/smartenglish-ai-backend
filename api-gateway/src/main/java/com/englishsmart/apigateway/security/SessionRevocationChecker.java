package com.englishsmart.apigateway.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Duration;

/**
 * Kiểm tra phiên của access token đã bị thu hồi chưa (auth-service ghi khoá khi đăng xuất từ xa
 * hoặc khi tài khoản quản trị đăng nhập ở thiết bị khác). Redis lỗi thì cho qua để không làm sập toàn hệ thống.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SessionRevocationChecker {

    private static final String KEY_PREFIX = "auth:revoked-sid:";

    private final ReactiveStringRedisTemplate redisTemplate;

    public Mono<Boolean> isRevoked(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return Mono.just(false);
        }
        return redisTemplate.hasKey(KEY_PREFIX + sessionId)
                .timeout(Duration.ofSeconds(2))
                .defaultIfEmpty(false)
                .onErrorResume(e -> {
                    log.warn("Không kiểm tra được phiên {} trên Redis: {}", sessionId, e.getMessage());
                    return Mono.just(false);
                });
    }
}
