package com.englishsmart.notification.service.impl;

import com.englishsmart.notification.cache.RedisCacheService;
import com.englishsmart.notification.dispatcher.sse.SseEmitterRegistry;
import com.englishsmart.notification.dto.request.CreateNotificationRequest;
import com.englishsmart.notification.dto.request.SendEmailRequest;
import com.englishsmart.notification.dto.response.NotificationResponse;
import com.englishsmart.notification.entity.Notification;
import com.englishsmart.notification.entity.PushToken;
import com.englishsmart.notification.repository.NotificationRepository;
import com.englishsmart.notification.repository.PushTokenRepository;
import com.englishsmart.notification.service.EmailService;
import com.englishsmart.notification.service.NotificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final EmailService emailService;
    private final ModelMapper modelMapper;
    private final RedisCacheService cacheService;
    private final SseEmitterRegistry sseRegistry;
    private final PushTokenRepository pushTokenRepository;
    private final ObjectMapper objectMapper;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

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

        // Gửi Realtime SSE, Expo Push và Email (nếu có)
        sendRealtimeAndPush(saved, saved.getChannel(), request.getUserEmail());

        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public List<NotificationResponse> createBulkNotifications(CreateNotificationRequest request) {
        List<Long> userIds = request.getUserIds();
        if (userIds == null || userIds.isEmpty()) {
            return Collections.emptyList();
        }

        List<Notification> notificationsToSave = new ArrayList<>();
        for (Long uid : userIds) {
            if (uid == null) continue;
            Notification notif = Notification.builder()
                    .userId(uid)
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
            notificationsToSave.add(notif);
        }

        List<Notification> savedList = notificationRepository.saveAll(notificationsToSave);
        log.info("Đã tạo hàng loạt {} thông báo in-app cho người dùng", savedList.size());

        List<NotificationResponse> responses = new ArrayList<>();
        String channel = (request.getChannel() != null ? request.getChannel() : "IN_APP").toUpperCase();

        for (Notification saved : savedList) {
            Long uid = saved.getUserId();
            cacheService.delete(UNREAD_COUNT_CACHE_PREFIX + uid);
            responses.add(mapToResponse(saved));

            sendRealtimeAndPush(saved, channel, request.getUserEmail());
        }

        return responses;
    }

    private void sendRealtimeAndPush(Notification saved, String rawChannel, String userEmail) {
        String channel = rawChannel != null ? rawChannel.toUpperCase() : "IN_APP";
        Long uid = saved.getUserId();

        // 1. Gửi Realtime SSE tới tab trình duyệt của user nếu đang mở
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("id", saved.getId());
            payload.put("recipientId", uid);
            payload.put("userId", uid);
            payload.put("title", saved.getTitle());
            payload.put("content", saved.getContent());
            payload.put("body", saved.getContent());
            payload.put("type", saved.getType());
            payload.put("channel", saved.getChannel());
            payload.put("targetLink", saved.getTargetLink() != null ? saved.getTargetLink() : "");
            payload.put("senderName", saved.getSenderName());
            payload.put("timestamp", OffsetDateTime.now().toString());

            boolean sent = sseRegistry.sendToUser(uid, "NOTIFICATION", payload);
            if (sent) {
                log.info("Đã phát SSE realtime thành công tới user: {}", uid);
            }
        } catch (Exception e) {
            log.debug("Không thể gửi SSE realtime tới user {}: {}", uid, e.getMessage());
        }

        // 2. Gửi Expo Push Notification nếu kênh là PUSH hoặc ALL
        if (channel.contains("PUSH") || channel.contains("ALL")) {
            sendExpoPushAsync(uid, saved.getTitle(), saved.getContent(), saved.getTargetLink());
        }

        // 3. Gửi Email nếu kênh là EMAIL hoặc ALL và có email người nhận
        if ((channel.contains("EMAIL") || channel.contains("ALL")) && userEmail != null && !userEmail.isBlank()) {
            emailService.sendEmail(SendEmailRequest.builder()
                    .to(userEmail)
                    .subject(saved.getTitle())
                    .templateType("GENERAL")
                    .templateVariables(Map.of("message", saved.getContent()))
                    .build());
        }
    }

    private void sendExpoPushAsync(Long userId, String title, String body, String targetLink) {
        try {
            List<PushToken> tokens = pushTokenRepository.findByUserIdAndIsActiveTrue(userId);
            if (tokens.isEmpty()) return;

            List<Map<String, Object>> messages = new ArrayList<>();
            for (PushToken pt : tokens) {
                Map<String, Object> msg = new HashMap<>();
                msg.put("to", pt.getToken());
                msg.put("title", title);
                msg.put("body", body);
                msg.put("sound", "default");
                msg.put("priority", "high");
                msg.put("channelId", "smartenglish-default");

                Map<String, Object> data = new HashMap<>();
                data.put("targetLink", targetLink != null ? targetLink : "");
                msg.put("data", data);

                messages.add(msg);
            }

            String requestBody = objectMapper.writeValueAsString(messages);
            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create("https://exp.host/--/api/v2/push/send"))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .timeout(Duration.ofSeconds(10))
                    .build();

            httpClient.sendAsync(httpRequest, HttpResponse.BodyHandlers.ofString())
                    .thenAccept(res -> log.info("Đã gửi Expo Push tới user {}: status {}", userId, res.statusCode()))
                    .exceptionally(ex -> {
                        log.warn("Lỗi gửi Expo Push tới user {}: {}", userId, ex.getMessage());
                        return null;
                    });
        } catch (Exception ex) {
            log.warn("Không thể chuẩn bị gửi Expo Push cho user {}: {}", userId, ex.getMessage());
        }
    }

    private NotificationResponse mapToResponse(Notification n) {
        NotificationResponse res = modelMapper.map(n, NotificationResponse.class);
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
