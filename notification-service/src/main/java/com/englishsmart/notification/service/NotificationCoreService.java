package com.englishsmart.notification.service;

import com.englishsmart.notification.dto.request.CanonicalNotificationIntent;
import com.englishsmart.notification.dto.request.UpdateUserSettingsRequest;
import com.englishsmart.notification.dto.response.DeliveryAttemptResponse;
import com.englishsmart.notification.dto.response.NotificationTemplateResponse;
import com.englishsmart.notification.dto.response.UserSettingsResponse;

import java.util.List;

public interface NotificationCoreService {

    /**
     * Xử lý Canonical Notification Intent với Idempotency, Preferences và Fan-out per channel
     */
    List<DeliveryAttemptResponse> processIntent(CanonicalNotificationIntent intent);

    /**
     * Lấy danh sách kết quả phân phối của một sự kiện
     */
    List<DeliveryAttemptResponse> getDeliveryStatuses(String eventId);

    /**
     * Lấy danh sách các mẫu thông báo (Templates) đang hoạt động
     */
    List<NotificationTemplateResponse> getActiveTemplates();

    /**
     * Lấy cài đặt kênh thông báo của người dùng
     */
    UserSettingsResponse getUserSettings(Long userId);

    /**
     * Cập nhật cài đặt kênh thông báo của người dùng
     */
    UserSettingsResponse updateUserSettings(Long userId, UpdateUserSettingsRequest request);
}
