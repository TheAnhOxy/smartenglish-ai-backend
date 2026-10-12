package com.englishsmart.notification.service.impl;

import com.englishsmart.notification.cache.RedisCacheService;
import com.englishsmart.notification.dto.request.RegisterPushTokenRequest;
import com.englishsmart.notification.entity.PushToken;
import com.englishsmart.notification.enums.NotificationPlatform;
import com.englishsmart.notification.repository.PushTokenRepository;
import com.englishsmart.notification.service.PushTokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class PushTokenServiceImpl implements PushTokenService {

    private final PushTokenRepository pushTokenRepository;
    private final RedisCacheService cacheService;

    private static final String PUSH_TOKEN_CACHE_PREFIX = "push_tokens:user:";

    @Override
    @Transactional
    public PushToken registerToken(Long userId, RegisterPushTokenRequest request) {
        PushToken pushToken = pushTokenRepository.findByToken(request.getToken())
                .orElseGet(() -> PushToken.builder().token(request.getToken()).build());

        pushToken.setUserId(userId);

        NotificationPlatform platform = NotificationPlatform.ANDROID;
        if (request.getDeviceType() != null) {
            try {
                platform = NotificationPlatform.valueOf(request.getDeviceType().toUpperCase());
            } catch (Exception ignored) {}
        }
        pushToken.setPlatform(platform);
        pushToken.setIsActive(true);
        pushToken.setRevokedAt(null);

        PushToken saved = pushTokenRepository.save(pushToken);

        // Invalidate cache trên Redis
        cacheService.delete(PUSH_TOKEN_CACHE_PREFIX + userId);
        log.info("PushTokenServiceImpl: Đã đăng ký thành công token cho user {}", userId);

        return saved;
    }

    @Override
    @Transactional
    public void unregisterToken(Long userId, String token) {
        pushTokenRepository.findByToken(token).ifPresent(pt -> {
            if (pt.getUserId().equals(userId)) {
                pt.setIsActive(false);
                pt.setRevokedAt(OffsetDateTime.now());
                pushTokenRepository.save(pt);
                cacheService.delete(PUSH_TOKEN_CACHE_PREFIX + userId);
                log.info("PushTokenServiceImpl: Đã thu hồi token cho user {}", userId);
            }
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<PushToken> getActiveTokens(Long userId) {
        return pushTokenRepository.findByUserIdAndIsActiveTrue(userId);
    }
}
