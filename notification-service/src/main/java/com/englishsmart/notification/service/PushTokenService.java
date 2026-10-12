package com.englishsmart.notification.service;

import com.englishsmart.notification.dto.request.RegisterPushTokenRequest;
import com.englishsmart.notification.entity.PushToken;

import java.util.List;

public interface PushTokenService {

    /**
     * Đăng ký hoặc kích hoạt lại Expo Push Token cho người dùng
     */
    PushToken registerToken(Long userId, RegisterPushTokenRequest request);

    /**
     * Thu hồi token thiết bị khi người dùng đăng xuất
     */
    void unregisterToken(Long userId, String token);

    /**
     * Lấy danh sách push tokens đang hoạt động của người dùng
     */
    List<PushToken> getActiveTokens(Long userId);
}
