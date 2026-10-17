package com.englishsmart.notification.service;

import com.englishsmart.notification.dto.request.CreateNotificationRequest;
import com.englishsmart.notification.dto.response.NotificationResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NotificationService {

    Page<NotificationResponse> getNotifications(Long userId, Boolean unreadOnly, Pageable pageable);

    long getUnreadCount(Long userId);

    NotificationResponse markAsRead(Long id, Long userId);

    int markAllAsRead(Long userId);

    void deleteNotification(Long id, Long userId);

    NotificationResponse createNotification(CreateNotificationRequest request);

    java.util.List<NotificationResponse> createBulkNotifications(CreateNotificationRequest request);
}
