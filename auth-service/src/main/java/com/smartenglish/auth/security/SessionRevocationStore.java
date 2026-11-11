package com.smartenglish.auth.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Collection;

/**
 * Ghi các phiên (claim "sid" trong access token) vừa bị thu hồi vào Redis để API Gateway chặn ngay
 * access token còn hạn của phiên đó, thay vì chờ token tự hết hạn sau 24 giờ.
 * Khoá sống lâu hơn access token một chút; sau đó token cũ cũng đã hết hạn.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SessionRevocationStore {

    public static final String KEY_PREFIX = "auth:revoked-sid:";
    private static final Duration TTL = Duration.ofHours(25);

    /** Không có Redis (vd: môi trường test) thì bỏ qua, phiên vẫn bị thu hồi trong DB. */
    private final ObjectProvider<StringRedisTemplate> redisTemplate;

    public void markRevoked(Collection<Long> sessionIds) {
        StringRedisTemplate redis = redisTemplate.getIfAvailable();
        if (sessionIds == null || redis == null) return;
        for (Long id : sessionIds) {
            if (id == null) continue;
            try {
                redis.opsForValue().set(KEY_PREFIX + id, "1", TTL);
            } catch (RuntimeException e) {
                // Redis lỗi: phiên vẫn bị thu hồi trong DB (không làm mới được), chỉ chậm chặn access token
                log.warn("Không ghi được phiên thu hồi {} vào Redis: {}", id, e.getMessage());
            }
        }
    }
}
