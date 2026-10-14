package com.englishsmart.notification.service;

import com.englishsmart.notification.cache.RedisCacheService;
import com.englishsmart.notification.dto.request.RegisterPushTokenRequest;
import com.englishsmart.notification.entity.PushToken;
import com.englishsmart.notification.enums.NotificationPlatform;
import com.englishsmart.notification.repository.PushTokenRepository;
import com.englishsmart.notification.service.impl.PushTokenServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PushTokenServiceTest {

    @Mock
    private PushTokenRepository pushTokenRepository;

    @Mock
    private RedisCacheService cacheService;

    @InjectMocks
    private PushTokenServiceImpl pushTokenService;

    @Test
    @DisplayName("PushTokenService: Đăng ký token mới và xóa cache redis")
    void testRegisterToken_Success() {
        RegisterPushTokenRequest req = RegisterPushTokenRequest.builder()
                .token("ExponentPushToken[device123]")
                .deviceType("IOS")
                .deviceName("iPhone 15 Pro")
                .build();

        when(pushTokenRepository.findByToken("ExponentPushToken[device123]")).thenReturn(Optional.empty());
        when(pushTokenRepository.save(any(PushToken.class))).thenAnswer(inv -> inv.getArgument(0));

        PushToken result = pushTokenService.registerToken(88L, req);

        assertNotNull(result);
        assertEquals(88L, result.getUserId());
        assertEquals("ExponentPushToken[device123]", result.getToken());
        assertEquals(NotificationPlatform.IOS, result.getPlatform());
        assertTrue(result.getIsActive());

        verify(pushTokenRepository).save(any(PushToken.class));
        verify(cacheService).delete(eq("push_tokens:user:88"));
    }

    @Test
    @DisplayName("PushTokenService: Thu hồi token khi đăng xuất và xóa cache redis")
    void testUnregisterToken_Success() {
        PushToken existing = PushToken.builder()
                .id(1L)
                .userId(88L)
                .token("ExponentPushToken[device123]")
                .isActive(true)
                .build();

        when(pushTokenRepository.findByToken("ExponentPushToken[device123]")).thenReturn(Optional.of(existing));

        pushTokenService.unregisterToken(88L, "ExponentPushToken[device123]");

        assertFalse(existing.getIsActive());
        assertNotNull(existing.getRevokedAt());

        verify(pushTokenRepository).save(existing);
        verify(cacheService).delete(eq("push_tokens:user:88"));
    }
}
