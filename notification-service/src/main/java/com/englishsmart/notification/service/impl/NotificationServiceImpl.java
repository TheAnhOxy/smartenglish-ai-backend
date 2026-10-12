package com.englishsmart.notification.service.impl;

import com.englishsmart.notification.cache.RedisCacheService;
import com.englishsmart.notification.dto.request.CreateNotificationRequest;
import com.englishsmart.notification.dto.request.SendEmailRequest;
import com.englishsmart.notification.dto.response.NotificationResponse;
import com.englishsmart.notification.entity.Notification;
import com.englishsmart.notification.repository.NotificationRepository;
import com.englishsmart.notification.service.EmailService;
import com.englishsmart.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final EmailService emailService;
    private final ModelMapper modelMapper;
    private final RedisCacheService cacheService;

    private static final String UNREAD_COUNT_CACHE_PREFIX = "unread_count:user:";
    private static final Duration UNREAD_COUNT_TTL = Duration.ofMinutes(5);

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponse> getNotifications(Long userId, Boolean unreadOnly, Pageable pageable) {
        Page<Notification> page;
        if (Boolean.TRUE.equals(unreadOnly)) {
            page = notificationRepository.findByUserIdAndIsReadOrderByCreatedAtDesc(userId, false, pageable);
        } else {
            page = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        }
        return page.map(this::mapToResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        String cacheKey = UNREAD_COUNT_CACHE_PREFIX + userId;
        Optional<Long> cached = cacheService.get(cacheKey, Long.class);
        if (cached.isPresent()) {
            return cached.get();
        }

        long count = notificationRepository.countByUserIdAndIsReadFalse(userId);
        cacheService.set(cacheKey, count, UNREAD_COUNT_TTL);
        return count;
    }

    @Override
    @Transactional
    public NotificationResponse markAsRead(Long id, Long userId) {
        Notification notif = notificationRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thông báo với ID: " + id));

        if (!Boolean.TRUE.equals(notif.getIsRead())) {
            notif.setIsRead(true);
            notif.setReadAt(OffsetDateTime.now());
            notif = notificationRepository.save(notif);

            // Invalidate cache
            cacheService.delete(UNREAD_COUNT_CACHE_PREFIX + userId);
        }
        return mapToResponse(notif);
    }

    @Override
    @Transactional
    public int markAllAsRead(Long userId) {
        int updatedCount = notificationRepository.markAllAsRead(userId, OffsetDateTime.now());
        cacheService.delete(UNREAD_COUNT_CACHE_PREFIX + userId);
        return updatedCount;
    }

    @Override
    @Transactional
    public void deleteNotification(Long id, Long userId) {
        Notification notif = notificationRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thông báo với ID: " + id));
        notificationRepository.delete(notif);
        cacheService.delete(UNREAD_COUNT_CACHE_PREFIX + userId);
    }

    @Override
    @Transactional
    public NotificationResponse createNotification(CreateNotificationRequest request) {
        Notification notification = Notification.builder()
                .userId(request.getUserId())
                .title(request.getTitle())
                .content(request.getContent())
                .type(request.getType() != null ? request.getType() : "SYSTEM")
                .channel(request.getChannel() != null ? request.getChannel() : "IN_APP")
                .targetLink(request.getTargetLink())
                .senderId(request.getSenderId())
                .senderName(request.getSenderName() != null ? request.getSenderName() : "Hệ thống SmartEnglish")
                .senderAvatar(request.getSenderAvatar())
                .metadata(request.getMetadata())
                .isRead(false)
                .build();

        Notification saved = notificationRepository.save(notification);
        log.info("Đã tạo thông báo in-app ID: {} cho user: {}", saved.getId(), saved.getUserId());

        // Invalidate cache unread count
        cacheService.delete(UNREAD_COUNT_CACHE_PREFIX + request.getUserId());

        // Nếu kênh là EMAIL hoặc ALL -> Gửi email
        String channel = saved.getChannel().toUpperCase();
        if ((channel.contains("EMAIL") || channel.contains("ALL")) && request.getUserEmail() != null) {
            emailService.sendEmail(SendEmailRequest.builder()
                    .to(request.getUserEmail())
                    .subject(request.getTitle())
                    .templateType("GENERAL")
                    .templateVariables(Map.of("message", request.getContent()))
                    .build());
        }

        return mapToResponse(saved);
    }

    private NotificationResponse mapToResponse(Notification n) {
        // Dùng ModelMapper map tự động các trường cùng tên
        NotificationResponse res = modelMapper.map(n, NotificationResponse.class);
        // Thiết lập trường tính toán timeAgo
        res.setTimeAgo(formatTimeAgo(n.getCreatedAt()));
        return res;
    }

    private String formatTimeAgo(OffsetDateTime dateTime) {
        if (dateTime == null) return "Vừa xong";
        Duration duration = Duration.between(dateTime, OffsetDateTime.now());
        long seconds = Math.max(0, duration.getSeconds());
        if (seconds < 60) return "Vừa xong";
        if (seconds < 3600) return (seconds / 60) + " phút trước";
        if (seconds < 86400) return (seconds / 3600) + " giờ trước";
        if (seconds < 172800) return "Hôm qua";
        if (seconds < 604800) return (seconds / 86400) + " ngày trước";
        return dateTime.toLocalDate().toString();
    }
}
